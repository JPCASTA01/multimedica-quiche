const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');

const template = fs.readFileSync('src/main/resources/templates/layout/page.html', 'utf8');
const source = template.match(/<script>([\s\S]*?)<\/script>/)[1];
const initialContent = template.match(/name="viewport"\s+content="([^"]+)"/)[1];

function viewport(width, touch = false) {
  let content = initialContent, writes = 0, pan = false;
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

test('phone and tablets preserve the desktop canvas with unrestricted zoom', () => {
  for (const width of [390, 768, 980, 1024, 1280, 1366]) {
    const v = viewport(width, true);
    assert.equal(v.read().content, 'width=1280, initial-scale=1, viewport-fit=cover');
    assert.equal(v.read().pan, true);
    assert.doesNotMatch(v.read().content, /maximum-scale|minimum-scale|user-scalable=no/);
  }
});

test('pinch zoom, orientation and keyboard resize do not reset the viewport', () => {
  const v = viewport(1024, true);
  assert.match(v.read().content, /width=1280, initial-scale=1,/);
  assert.equal(v.read().pan, true);
  v.context.window.visualViewport = {width: 1280, scale: 0.8};
  v.context.window.MedidentViewport.refresh();
  assert.equal(v.read().writes, 0);
  v.context.window.visualViewport = {width: 768, scale: 1};
  v.context.window.MedidentViewport.refresh();
  assert.match(v.read().content, /^width=1280/);
  assert.equal(v.read().pan, true);
  v.context.window.visualViewport = {width:195, scale:2};
  v.context.window.MedidentViewport.refresh();
  assert.equal(v.read().writes, 0);
});

test('desktop retains its institutional base width without tablet panning', () => {
  for (const [width, touch] of [[1280, false], [1440, false], [1024, false]]) {
    const v = viewport(width, touch);
    assert.equal(v.read().content, 'width=1280, initial-scale=1, viewport-fit=cover');
    assert.equal(v.read().pan, false);
  }
});
