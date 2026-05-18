export function nowIso() {
  return new Date().toISOString();
}

export function formatDateFromSeconds(value) {
  if (value === null || value === undefined || value === "") return "";

  // ISO 字符串
  if (typeof value === "string" && value.indexOf("T") >= 0) {
    return value.slice(0, 10);
  }

  // 秒级时间戳（字符串或数字）
  let tsMs = null;
  if (typeof value === "number") {
    tsMs = value * 1000;
  } else if (typeof value === "string") {
    const num = Number(value);
    if (!Number.isNaN(num)) tsMs = num * 1000;
  }

  if (tsMs !== null) {
    const d = new Date(tsMs);
    if (!Number.isNaN(d.getTime())) {
      const y = d.getFullYear();
      const m = String(d.getMonth() + 1).padStart(2, "0");
      const day = String(d.getDate()).padStart(2, "0");
      return `${y}-${m}-${day}`;
    }
  }

  // 兜底
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return "";
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

