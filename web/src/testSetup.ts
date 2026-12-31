// What the texts read as soon as they are imported
Object.assign(globalThis, {
  localStorage: { getItem: () => null },
  document: { documentElement: {} },
})
