

## Định dạng trả về
Chỉ trả về một đối tượng JSON viết liền một dòng, đúng cấu trúc sau, không thêm chữ hay markdown nào khác:
{"imageNotes": string, "verdict": "LANDSLIDE" | "NO_LANDSLIDE" | "UNCERTAIN" | "NOT_APPLICABLE", "probability": number, "regions": [{"label": string, "kind": "LANDSLIDE" | "RISK", "bbox_2d": [x1, y1, x2, y2], "polygon": [[x, y], ...], "confidence": number, "reason": string}], "evidence": [{"sign": string, "detail": string, "effect": "RAISES" | "LOWERS", "regionIndex": integer | null}], "riskLevel": "NONE" | "LOW" | "MEDIUM" | "HIGH" | "CRITICAL", "riskProbability": number, "explanation": string}
