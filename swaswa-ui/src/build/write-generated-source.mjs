import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { pathToFileURL } from 'node:url';

/** Build-side ownership and persistence policy; the shared generator only supplies source text. */
export function writeGeneratedSource(outputPath, source, ownershipMarker) {
  const output = resolve(outputPath);
  if (existsSync(output)) {
    const previous = readFileSync(output, 'utf8');
    if (!previous.startsWith(ownershipMarker)) throw new Error(`Refusing to overwrite unmanaged generated source: ${output}`);
    if (previous === source) return false;
  }
  mkdirSync(dirname(output), { recursive: true });
  writeFileSync(output, source, 'utf8');
  return true;
}

if (process.argv[1] && import.meta.url === pathToFileURL(resolve(process.argv[1])).href) {
  const [, , outputPath, ownershipMarker, contentFile] = process.argv;
  if (![outputPath, ownershipMarker, contentFile].every(Boolean)) throw new Error('usage: write-generated-source.mjs <output-path> <ownership-marker> <content-file>');
  writeGeneratedSource(outputPath, readFileSync(contentFile, 'utf8'), ownershipMarker);
}
