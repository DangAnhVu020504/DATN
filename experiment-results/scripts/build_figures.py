import csv
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyBboxPatch, FancyArrowPatch
import matplotlib.font_manager as fm

plt.rcParams["font.family"] = "DejaVu Sans"

# Architecture diagram
fig, ax = plt.subplots(figsize=(11, 4.2), dpi=220)
ax.set_xlim(0, 11)
ax.set_ylim(0, 4.2)
ax.axis("off")

boxes = [
    (0.35, 1.35, 2.2, 1.25, "Controller", "Tiếp nhận HTTP request\nvà kiểm tra dữ liệu đầu vào", "#DCE9F7"),
    (4.25, 1.35, 2.2, 1.25, "Service", "Xử lý nghiệp vụ\nvà điều phối các thành phần", "#D9EAD3"),
    (8.15, 1.35, 2.2, 1.25, "Repository", "Truy xuất dữ liệu\nqua JPA", "#FCE5CD"),
]
for x, y, w, h, title, desc, color in boxes:
    box = FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.04,rounding_size=0.12",
                         linewidth=1.4, edgecolor="#44546A", facecolor=color)
    ax.add_patch(box)
    ax.text(x + w/2, y + h - 0.34, title, ha="center", va="center", fontsize=14, fontweight="bold", color="#1F2937")
    ax.text(x + w/2, y + 0.38, desc, ha="center", va="center", fontsize=10.5, color="#1F2937")

def arrow(x1, y1, x2, y2, label):
    arr = FancyArrowPatch((x1, y1), (x2, y2), arrowstyle="-|>", mutation_scale=18,
                          linewidth=1.8, color="#44546A", shrinkA=0, shrinkB=0)
    ax.add_patch(arr)
    ax.text((x1+x2)/2, y1 + 0.2, label, ha="center", va="bottom", fontsize=10.5, color="#44546A")

arrow(2.55, 1.98, 4.25, 1.98, "gọi nghiệp vụ")
arrow(6.45, 1.98, 8.15, 1.98, "truy vấn")

# Database box
db = FancyBboxPatch((8.45, 0.18), 1.6, 0.65, boxstyle="round,pad=0.03,rounding_size=0.08",
                    linewidth=1.2, edgecolor="#44546A", facecolor="#F3F4F6")
ax.add_patch(db)
ax.text(9.25, 0.51, "MySQL / H2", ha="center", va="center", fontsize=10.5, color="#1F2937")
arr2 = FancyArrowPatch((9.25, 1.35), (9.25, 0.83), arrowstyle="<|-|>", mutation_scale=14,
                       linewidth=1.4, color="#44546A")
ax.add_patch(arr2)

ax.text(0.35, 3.55, "Kiến trúc tổng quát của hệ thống Speed Delivery", fontsize=15, fontweight="bold", color="#1F2937")
ax.text(0.35, 0.55, "Unit test dùng Mock thay Repository; Service là SUT chính.\nController được kiểm thử bằng MockMvc; Repository được kiểm thử bằng JPA slice với H2.",
        fontsize=10.2, color="#374151", va="center")
plt.tight_layout()
plt.savefig("experiment-results/figures/fig3_2_architecture.png", bbox_inches="tight", facecolor="white")
plt.close(fig)

# Coverage chart
rows = list(csv.DictReader(open("experiment-results/jacoco-summary.csv", encoding="utf-8-sig")))
classes = [r for r in rows if r["scope"].startswith("class:")]
classes.sort(key=lambda r: float(r["line_pct"]))
labels = [r["scope"].replace("class:", "") for r in classes]
values = [float(r["line_pct"]) for r in classes]
colors = ["#C0504D" if v < 90 else "#4F81BD" for v in values]

fig, ax = plt.subplots(figsize=(9.2, 6.2), dpi=220)
bars = ax.barh(labels, values, color=colors, height=0.62)
ax.axvline(90, color="#C0504D", linestyle="--", linewidth=2, label="Ngưỡng 90%")
for bar, v in zip(bars, values):
    ax.text(v + 0.7, bar.get_y() + bar.get_height()/2, f"{v:.2f}%", va="center", fontsize=10)
ax.set_xlim(0, 108)
ax.set_xlabel("Độ bao phủ dòng (%)", fontsize=11)
ax.set_title("Độ bao phủ dòng của 12 lớp Service so với ngưỡng 90%", fontsize=13, fontweight="bold")
ax.legend(loc="lower right", fontsize=10)
ax.grid(axis="x", linestyle=":", alpha=0.45)
ax.set_axisbelow(True)
plt.tight_layout()
plt.savefig("experiment-results/figures/fig3_15_coverage.png", bbox_inches="tight", facecolor="white")
plt.close(fig)
print("figures written")

