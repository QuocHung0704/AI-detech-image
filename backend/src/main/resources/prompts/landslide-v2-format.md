

## Định dạng trả về
Chỉ trả về một đối tượng JSON đúng cấu trúc sau, không thêm chữ hay markdown nào khác:
{"imageNotes": string, "verdict": "LANDSLIDE" | "NO_LANDSLIDE" | "UNCERTAIN" | "NOT_APPLICABLE", "probability": number, "regions": [{"label": string, "points": [{"x": integer, "y": integer}], "confidence": number, "reason": string}], "evidence": [{"sign": string, "detail": string, "regionIndex": integer | null}], "explanation": string}
