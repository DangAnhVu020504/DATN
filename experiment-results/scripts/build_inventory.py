#!/usr/bin/env python3
"""Build the test inventory and Surefire summary from the actual source and XML."""
from __future__ import annotations

import csv
import re
import xml.etree.ElementTree as ET
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
BACKEND = ROOT / "speed-backend"
TEST_SRC = BACKEND / "src" / "test" / "java"
XML_DIR = ROOT / "experiment-results" / "raw" / "suite" / "run-05-surefire"
OUT_DIR = ROOT / "experiment-results"

TEST_ANNOTATION = re.compile(r"^\s*@(Test|ParameterizedTest|RepeatedTest|TestFactory)\b", re.MULTILINE)
PACKAGE_RE = re.compile(r"^\s*package\s+([\w.]+)\s*;", re.MULTILINE)
CLASS_RE = re.compile(r"\b(?:class|record)\s+(\w+)")
SUPPORT_FILES = {"ControllerTestSupport.java", "EntityFixtures.java", "TestObjectMapper.java"}
EXPERIMENT_CLASSES = {"PaymentMockExperiment", "PaymentRealRepositoryExperiment"}


def classify(path: Path, text: str) -> tuple[str, str]:
    has_mockito = bool(
        re.search(r"MockitoExtension|@Mock\b|@InjectMocks\b|Mockito\.mock\(|@MockitoBean\b|BDDMockito", text)
    )
    if "@DataJpaTest" in text:
        return "JPA Slice", "No"
    if "@SpringBootTest" in text:
        return "Spring Context/Integration", "No"
    if "@WebMvcTest" in text:
        return "MVC Slice (Spring)", "Yes"
    if "MockMvcBuilders.standaloneSetup" in text:
        return "Unit Test (Mock) - Standalone MVC", "Yes"
    if "demo" in path.parts:
        return ("Demo (Mockito)" if has_mockito else "Demo (Spring Context)"), ("Yes" if has_mockito else "No")
    if has_mockito:
        return "Unit Test (Mock)", "Yes"
    return "Unit Test (No Mock)", "No"


def sut_for(class_name: str, package: str) -> str:
    if class_name.endswith("ServiceImplTest"):
        return class_name[: -len("Test")]
    if class_name.endswith("ControllerTest"):
        return class_name[: -len("Test")]
    if class_name.endswith("RepositoryTest"):
        return class_name[: -len("Test")]
    mapping = {
        "SecurityConfigTest": "SecurityConfig",
        "SecurityConfigWebTest": "SecurityConfig",
        "SwaggerConfigTest": "SwaggerConfig",
        "GlobalExceptionHandlerTest": "GlobalExceptionHandler",
        "DomainExceptionTest": "exception package",
        "EntityDefaultsAndLifecycleTest": "entity package",
        "ApiResponseTest": "ApiResponse",
        "RequestValidationTest": "dto.request",
        "RequestDeserializationTest": "dto.request",
        "ResponseSerializationTest": "dto.response",
        "JwtAuthenticationFilterTest": "JwtAuthenticationFilter",
        "JwtTokenProviderTest": "JwtTokenProvider",
        "CustomUserDetailsServiceTest": "CustomUserDetailsService",
        "SpeedApplicationTest": "SpeedApplication",
        "MockingDemoTest": "AuthService (demo)",
        "SpringContextDemoTest": "AuthService (demo)",
        "PaymentMockExperiment": "PaymentServiceImpl.processPayment",
        "PaymentRealRepositoryExperiment": "PaymentServiceImpl.processPayment",
    }
    return mapping.get(class_name, package)


def load_surefire() -> dict[str, dict[str, float]]:
    aggregate: dict[str, dict[str, float]] = defaultdict(
        lambda: {"tests": 0, "failures": 0, "errors": 0, "skipped": 0, "time": 0.0, "files": 0}
    )
    for xml_file in sorted(XML_DIR.glob("TEST-*.xml")):
        suite = ET.parse(xml_file).getroot()
        name = suite.attrib["name"]
        top = name.split("$")[0]
        row = aggregate[top]
        row["tests"] += int(suite.attrib.get("tests", 0))
        row["failures"] += int(suite.attrib.get("failures", 0))
        row["errors"] += int(suite.attrib.get("errors", 0))
        row["skipped"] += int(suite.attrib.get("skipped", 0))
        row["time"] += float(suite.attrib.get("time", 0.0))
        row["files"] += 1
    return aggregate


def main() -> None:
    surefire = load_surefire()
    rows = []
    for path in sorted(TEST_SRC.rglob("*.java")):
        if path.name in SUPPORT_FILES:
            continue
        text = path.read_text(encoding="utf-8", errors="replace")
        methods = TEST_ANNOTATION.findall(text)
        if not methods:
            continue
        package_match = PACKAGE_RE.search(text)
        package = package_match.group(1) if package_match else ""
        class_match = CLASS_RE.search(text)
        class_name = class_match.group(1) if class_match else path.stem
        if class_name in EXPERIMENT_CLASSES:
            continue
        classification, uses_mock = classify(path, text)
        stats = surefire.get(f"{package}.{class_name}", {"tests": 0, "failures": 0, "errors": 0, "skipped": 0, "time": 0.0, "files": 0})
        rows.append(
            {
                "stt": len(rows) + 1,
                "test_file": str(path.relative_to(ROOT)).replace("\\", "/"),
                "test_class": class_name,
                "package": package,
                "sut": sut_for(class_name, package),
                "test_methods": len(methods),
                "parameterized_methods": methods.count("ParameterizedTest"),
                "executions": int(stats["tests"]),
                "time_seconds": round(stats["time"], 3),
                "classification": classification,
                "uses_mock": uses_mock,
                "surefire_xml_files": int(stats["files"]),
                "note": "",
            }
        )

    # A/B experiment classes are compiled but excluded from the default Surefire run.
    for class_name, classification in (
        ("PaymentMockExperiment", "A/B Experiment (Mockito)"),
        ("PaymentRealRepositoryExperiment", "A/B Experiment (Spring Context + H2)"),
    ):
        rows.append(
            {
                "stt": len(rows) + 1,
                "test_file": f"speed-backend/src/test/java/com/speed/delivery/demo/{class_name}.java",
                "test_class": class_name,
                "package": "com.speed.delivery.demo",
                "sut": "PaymentServiceImpl.processPayment",
                "test_methods": 1,
                "parameterized_methods": 0,
                "executions": 0,
                "time_seconds": 0.0,
                "classification": classification,
                "uses_mock": "Yes" if class_name == "PaymentMockExperiment" else "No",
                "surefire_xml_files": 0,
                "note": "Chạy riêng bằng -Dtest; 1 phương thức, 500 vòng nghiệp vụ mỗi lượt đo",
            }
        )

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    inventory_path = OUT_DIR / "test-inventory.csv"
    with inventory_path.open("w", newline="", encoding="utf-8-sig") as fh:
        writer = csv.DictWriter(fh, fieldnames=list(rows[0].keys()))
        writer.writeheader()
        writer.writerows(rows)

    summary_rows = []
    for full_name, stats in sorted(surefire.items()):
        summary_rows.append(
            {
                "test_class": full_name,
                "tests": int(stats["tests"]),
                "failures": int(stats["failures"]),
                "errors": int(stats["errors"]),
                "skipped": int(stats["skipped"]),
                "time_seconds": round(stats["time"], 3),
                "xml_files": int(stats["files"]),
            }
        )
    summary_path = OUT_DIR / "surefire-summary.csv"
    with summary_path.open("w", newline="", encoding="utf-8-sig") as fh:
        writer = csv.DictWriter(fh, fieldnames=list(summary_rows[0].keys()))
        writer.writeheader()
        writer.writerows(summary_rows)

    normal_rows = [r for r in rows if r["surefire_xml_files"] > 0]
    total_methods = sum(r["test_methods"] for r in normal_rows)
    total_executions = sum(r["executions"] for r in normal_rows)
    print(f"test classes (default suite): {len(normal_rows)}")
    print(f"test methods (default suite): {total_methods}")
    print(f"executions (default suite): {total_executions}")
    print(f"surefire aggregate: {sum(int(s['tests']) for s in surefire.values())}")
    print(f"wrote: {inventory_path}")
    print(f"wrote: {summary_path}")


if __name__ == "__main__":
    main()
