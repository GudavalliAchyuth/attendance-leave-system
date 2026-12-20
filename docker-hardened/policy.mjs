// Review the version floor and package inventory whenever dependencies change.
export function evaluate(name, report) {
  const results = report.Results || [];
  const os = results.find(r => r.Class === 'os-pkgs' && r.Packages?.length);
  const packages = results.flatMap(r => r.Packages || []);
  const findings = results.flatMap(r => r.Vulnerabilities || []);
  const jarEntries = results.filter(r => r.Type === 'jar').flatMap(r => r.Packages || []).length;
  const gosuGo = results.find(r => r.Type === 'gobinary' && r.Target?.endsWith('/gosu'))
    ?.Packages?.find(p => p.Name === 'stdlib')?.Version;
  const nginx = packages.find(p => p.Name === 'nginx')?.Version;
  const version = /^1\.(30|31)\.(\d+)(?:-r\d+)?$/.exec(nginx || '');
  const problems = [];
  if (!os || os.Type !== (name === 'api' ? 'ubuntu' : 'alpine')) problems.push('Missing or unexpected OS inventory');
  if (name === 'web' && (!version || +version[2] < (version[1] === '30' ? 9 : 11))) problems.push('Review nginx version');
  if (name === 'api' && jarEntries < 128) problems.push('Java inventory below 128 entries');
  if (name === 'db' && !gosuGo) problems.push('Missing gosu runtime coverage');
  if (!['web','api','db'].includes(name)) problems.push('Unknown component');
  const counts = Object.fromEntries(['CRITICAL','HIGH','MEDIUM','LOW','UNKNOWN'].map(k =>
    [k,findings.filter(v => v.Severity === k).length]));
  const flagged = findings.filter(v => !['MEDIUM','LOW'].includes(v.Severity));
  if (flagged.length) problems.push('Review high, critical or unclassified findings');
  return {name,packages:packages.length,nginx,gosuGo,jarEntries,counts,total:findings.length,
    priority:flagged.map(v => [v.PkgName,v.VulnerabilityID,v.FixedVersion || 'unlisted']),problems};
}
