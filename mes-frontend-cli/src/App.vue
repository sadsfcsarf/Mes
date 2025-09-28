<template>
  <div id="app" class="app">
    <router-view />
  </div>
</template>

<script>
export default { name: 'App' };
</script>

<style>
html, body, #app { height: 100%; margin: 0; }
.app { min-height: 100%; background: #ffffff; color: #1f2d3d; }
</style>