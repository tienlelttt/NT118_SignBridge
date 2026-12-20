"use strict";
const test = require("node:test");
const assert = require("node:assert");
const { build, requestBody, parse, InvalidInput } = require("../prompts");

test("compose dựng prompt từ gloss, không nhận chỉ dẫn tự do", () => {
  const b = build("compose", { glosses: ["bác sĩ", "giúp đỡ"] });
  assert.match(b.prompt, /"bác sĩ \| giúp đỡ"/);
  assert.throws(() => build("chat", { prompt: "viết thơ" }), InvalidInput);
  assert.throws(() => build("compose", { glosses: [] }), InvalidInput);
  assert.throws(() => build("compose", { glosses: ["x".repeat(61)] }), InvalidInput);
});

test("extract ép kết quả nằm trong từ vựng và lọc lại phía máy chủ", () => {
  const vocab = ["bác sĩ", "thuốc", "đau"];
  const b = build("extract", { sentence: "Bạn có đau không?", vocabulary: vocab });
  assert.deepStrictEqual(requestBody(b).generationConfig.responseSchema.items.enum, vocab);
  const raw = { candidates: [{ content: { parts: [{ text: '["đau","bịa ra","thuốc"]' }] } }] };
  assert.deepStrictEqual(parse(b, raw, vocab), { signs: ["đau", "thuốc"] });
});

test("summarize bỏ phần thought và giới hạn độ dài", () => {
  const b = build("summarize", { messages: [{ fromDeaf: false, text: "Uống thuốc 2 lần/ngày" }] });
  assert.match(b.prompt, /Người nghe: Uống thuốc/);
  const raw = { candidates: [{ content: { parts: [{ text: "suy nghĩ", thought: true }, { text: "• Uống thuốc" }] } }] };
  assert.deepStrictEqual(parse(b, raw, []), { text: "• Uống thuốc" });
  assert.throws(() => build("summarize", { messages: new Array(301).fill({ text: "a" }) }), InvalidInput);
});
