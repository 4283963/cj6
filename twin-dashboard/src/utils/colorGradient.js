export function getTemperatureColor(temperature, minTemp = 20, maxTemp = 200) {
  const t = Math.max(0, Math.min(1, (temperature - minTemp) / (maxTemp - minTemp)))
  
  const coldHue = 220
  const hotHue = 0
  
  const hue = coldHue + (hotHue - coldHue) * t
  const saturation = 0.8
  const lightness = 0.4 + t * 0.2
  
  return `hsl(${hue}, ${saturation * 100}%, ${lightness * 100}%)`
}

export function getTemperatureColorHex(temperature, minTemp = 20, maxTemp = 200) {
  const t = Math.max(0, Math.min(1, (temperature - minTemp) / (maxTemp - minTemp)))
  
  const coldColor = { r: 0, g: 100, b: 255 }
  const warmColor = { r: 255, g: 100, b: 0 }
  const hotColor = { r: 255, g: 0, b: 0 }
  
  let color
  if (t < 0.5) {
    const localT = t * 2
    color = {
      r: Math.round(coldColor.r + (warmColor.r - coldColor.r) * localT),
      g: Math.round(coldColor.g + (warmColor.g - coldColor.g) * localT),
      b: Math.round(coldColor.b + (warmColor.b - coldColor.b) * localT)
    }
  } else {
    const localT = (t - 0.5) * 2
    color = {
      r: Math.round(warmColor.r + (hotColor.r - warmColor.r) * localT),
      g: Math.round(warmColor.g + (hotColor.g - warmColor.g) * localT),
      b: Math.round(warmColor.b + (hotColor.b - warmColor.b) * localT)
    }
  }
  
  return `#${color.r.toString(16).padStart(2, '0')}${color.g.toString(16).padStart(2, '0')}${color.b.toString(16).padStart(2, '0')}`
}

export function generateGradientTexture(width = 256, height = 32) {
  const canvas = document.createElement('canvas')
  canvas.width = width
  canvas.height = height
  const ctx = canvas.getContext('2d')
  
  const gradient = ctx.createLinearGradient(0, 0, width, 0)
  
  gradient.addColorStop(0, '#0064ff')
  gradient.addColorStop(0.25, '#00c8ff')
  gradient.addColorStop(0.5, '#00ff64')
  gradient.addColorStop(0.75, '#ff9600')
  gradient.addColorStop(1, '#ff0000')
  
  ctx.fillStyle = gradient
  ctx.fillRect(0, 0, width, height)
  
  return canvas
}
