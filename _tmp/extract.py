import json, sys, re
p = sys.argv[1]
out = sys.argv[2]
raw = open(p, encoding='utf-8').read()
prefix = "The MCP server responded with: "
i = raw.find(prefix)
body = raw[i+len(prefix):] if i >= 0 else raw
body = body.strip()
data = json.loads(body)
text = data[0]["text"]
inner = json.loads(text)
content = inner.get("content", "")
open(out, "w", encoding='utf-8').write(content)
print("chars:", len(content), "next_token:", inner.get("next_token"))
