import { readdirSync, statSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const assetsDir = join(dirname(fileURLToPath(import.meta.url)), '..', 'dist', 'assets')
const limitBytes = 500 * 1024

const jsFiles = readdirSync(assetsDir)
  .filter((file) => file.endsWith('.js'))
  .map((file) => ({
    file,
    size: statSync(join(assetsDir, file)).size,
  }))

if (jsFiles.length === 0) {
  throw new Error('No JavaScript bundle found in dist/assets. Run the build first.')
}

const largest = jsFiles.reduce((currentLargest, file) => {
  return file.size > currentLargest.size ? file : currentLargest
})

if (largest.size > limitBytes) {
  const largestKb = (largest.size / 1024).toFixed(2)
  const limitKb = (limitBytes / 1024).toFixed(2)
  throw new Error(`Largest JS bundle ${largest.file} is ${largestKb} KiB, above the ${limitKb} KiB limit.`)
}

console.log(`Largest JS bundle ${largest.file} is ${(largest.size / 1024).toFixed(2)} KiB.`)