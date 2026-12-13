// Flora Ferox KubeJS check, loaded only by the GameTest server with -PwithKubeJS.
// CompatTests.kubejsTweaksApply reads the results.
ServerEvents.recipes(event => {
  event.shapeless('floraferox:rime_cocoon', ['minecraft:snowball', 'floraferox:moonrime']).id('kubejs:floraferox_snow_cocoon')
  event.remove({ id: 'floraferox:carrion_bait' })
  console.info('FLORAFEROX KUBEJS recipes edited')
})

ServerEvents.tags('item', event => {
  event.add('floraferox:herbs', 'minecraft:snowball')
  console.info('FLORAFEROX KUBEJS tags edited')
})
