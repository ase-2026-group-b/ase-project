// Cross-platform wrapper: runs the backend's Maven Wrapper (mvnw / mvnw.cmd) with the given arguments.
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const backendDir = path.join(path.dirname(fileURLToPath(import.meta.url)), '..', 'backend');
const isWindows = process.platform === 'win32';
// Absolute path, because some Windows setups do not resolve commands from the working directory.
const wrapper = isWindows ? `"${path.join(backendDir, 'mvnw.cmd')}"` : './mvnw';

const result = spawnSync(wrapper, process.argv.slice(2), {
  cwd: backendDir,
  stdio: 'inherit',
  shell: isWindows,
});
process.exit(result.status ?? 1);
