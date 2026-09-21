const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

const source = fs.readFileSync('src/main/resources/templates/layout/page.html', 'utf8')
  .match(/<script>([\s\S]*?)<\/script>/)[1];

function viewport(width, touch = false) {
  let content = '', writes = 0, pan = false;
  const context = {
    window: {innerWidth: width, visualViewport: {width, scale: 1}},
    navigator: {maxTouchPoints: touch ? 1 : 0},
    matchMedia: () => ({matches: touch}),
    document: {
      querySelector: () => ({getAttribute: () => content, setAttribute: (_, v) => {content = v; writes++;}}),
      documentElement: {classList: {toggle: (_, value) => {pan = value;}}}
    }
  };
  vm.runInNewContext(source, context);
  return {context, read: () => ({content, writes, pan})};
}

test('mobile and narrow tablet use the device width before first paint', () => {
  for (const width of [390, 768, 980]) {
    assert.match(viewport(width, true).read().content, /^width=device-width/);
  }
});

test('scaled tablet remains stable after its layout viewport expands', () => {
  const v = viewport(1024, true);
  assert.match(v.read().content, /width=1280, initial-scale=0.8,/);
  assert.equal(v.read().pan, true);
  v.context.window.visualViewport = {width: 1280, scale: 0.8};
  v.context.window.MedidentViewport.refresh();
  assert.equal(v.read().writes, 1);
  v.context.window.visualViewport = {width: 768, scale: 1};
  v.context.window.MedidentViewport.refresh();
  assert.match(v.read().content, /^width=device-width/);
  assert.equal(v.read().pan, false);
});

test('desktop retains its institutional base width without tablet panning', () => {
  for (const [width, touch] of [[1280, true], [1440, false], [1024, false]]) {
    const v = viewport(width, touch);
    assert.equal(v.read().content, 'width=1280, initial-scale=1, viewport-fit=cover');
    assert.equal(v.read().pan, false);
  }
});
