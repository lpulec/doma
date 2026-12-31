// Runs the mock API and the dev server together. Stopping one stops the other.
import { spawn } from 'node:child_process';
import { dirname, join } from 'node:path';
import { fileURLToPath } from 'node:url';

const root = join(dirname(fileURLToPath(import.meta.url)), '..');
const ng = join(root, 'node_modules/@angular/cli/bin/ng.js');

const children = [
  ['mock/server.ts'],
  [ng, 'serve', '--port', '4300', '--proxy-config', 'proxy.mock.conf.json'],
].map((args) => spawn(process.execPath, args, { cwd: root, stdio: 'inherit' }));

let stopping = false;
const stop = (code) => {
  if (stopping) {
    return;
  }
  stopping = true;
  children.forEach((child) => child.kill());
  process.exitCode = code;
};

children.forEach((child) => child.on('exit', (code) => stop(code ?? 0)));
['SIGINT', 'SIGTERM'].forEach((signal) => process.on(signal, () => stop(0)));
