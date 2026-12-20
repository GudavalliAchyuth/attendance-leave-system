import { test } from 'node:test';
import assert from 'node:assert/strict';
import { evaluate } from './policy.mjs';
function web(version, severity) {
  return {Results:[{Class:'os-pkgs',Type:'alpine',Packages:[{Name:'nginx',Version:version}],
    Vulnerabilities:severity?[{Severity:severity}]:[]}]};
}
test('missing inventory blocks every component', () => {
  for(const name of ['api','web','db']) assert.ok(evaluate(name,{}).problems.length);
});
test('scanner zero cannot override the nginx minimum', () => {
  for(const v of ['1.31.7-r1','1.30.8','1.32.0']) assert.ok(evaluate('web',web(v)).problems.length);
  for(const v of ['1.30.9-r0','1.31.11']) assert.deepEqual(evaluate('web',web(v)).problems,[]);
});
test('severity decisions preserve lower severity counts', () => {
  for(const s of ['HIGH','CRITICAL','UNKNOWN','other']) assert.ok(evaluate('web',web('1.30.9',s)).problems.length);
  const r=evaluate('web',web('1.30.9','MEDIUM'));
  assert.equal(r.counts.MEDIUM,1);
  assert.deepEqual(r.problems,[]);
});
test('OS-only coverage cannot clear the Java or gosu checks', () => {
  const r=web('1.30.9');
  assert.ok(evaluate('db',r).problems.length);
  r.Results[0].Type='ubuntu';
  assert.ok(evaluate('api',r).problems.length);
});
