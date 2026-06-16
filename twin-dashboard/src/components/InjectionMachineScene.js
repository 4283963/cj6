import * as THREE from 'three'
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js'
import { getTemperatureColorHex } from '../utils/colorGradient.js'

export class InjectionMachineScene {
  constructor(container, options = {}) {
    this.container = container
    this.scene = null
    this.camera = null
    this.renderer = null
    this.controls = null
    this.machine = null
    this.temperatureZones = {}
    this.clickableMeshes = []
    this.animationId = null
    this.clock = null
    this.raycaster = new THREE.Raycaster()
    this.mouse = new THREE.Vector2()
    
    this.onZoneClick = options.onZoneClick || null
    this.autoRotate = false
    
    this.temperatureData = {
      temp_barrel_1: 120,
      temp_barrel_2: 150,
      temp_barrel_3: 180,
      temp_nozzle: 190,
      temp_mold_1: 80,
      temp_mold_2: 85,
      temp_hydraulic_oil: 55,
      temp_motor: 70
    }
    
    this.vibrationData = {
      vibration_injection_unit: 10,
      vibration_clamp_unit: 12,
      vibration_hydraulic_pump: 15,
      vibration_motor: 12
    }
    
    this.sensorNames = {
      temp_barrel_1: '料筒温度-1区',
      temp_barrel_2: '料筒温度-2区',
      temp_barrel_3: '料筒温度-3区',
      temp_nozzle: '喷嘴温度',
      temp_mold_1: '模具温度-前模',
      temp_mold_2: '模具温度-后模',
      temp_hydraulic_oil: '液压油温度',
      temp_motor: '电机温度',
      vibration_injection_unit: '注射单元振动',
      vibration_clamp_unit: '合模单元振动',
      vibration_hydraulic_pump: '液压泵振动',
      vibration_motor: '电机振动'
    }
    
    this.vibrationComponents = {}
    this.vibrationBasePositions = {}
    
    this.minTemp = 20
    this.maxTemp = 200
    this.maxVibration = 50
    this.vibrationIntensity = 0.02
    
    this.init()
  }

  init() {
    const width = this.container.clientWidth
    const height = this.container.clientHeight

    this.scene = new THREE.Scene()
    this.scene.background = new THREE.Color(0x0a0e1a)
    this.scene.fog = new THREE.Fog(0x0a0e1a, 20, 60)

    this.camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 1000)
    this.camera.position.set(12, 8, 12)

    this.renderer = new THREE.WebGLRenderer({ antialias: true })
    this.renderer.setSize(width, height)
    this.renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
    this.renderer.shadowMap.enabled = true
    this.renderer.shadowMap.type = THREE.PCFSoftShadowMap
    this.renderer.toneMapping = THREE.ACESFilmicToneMapping
    this.renderer.toneMappingExposure = 1.2
    this.container.appendChild(this.renderer.domElement)

    this.controls = new OrbitControls(this.camera, this.renderer.domElement)
    this.controls.enableDamping = true
    this.controls.dampingFactor = 0.05
    this.controls.minDistance = 5
    this.controls.maxDistance = 30
    this.controls.maxPolarAngle = Math.PI / 2 + 0.1
    this.controls.target.set(0, 2, 0)

    this.clock = new THREE.Clock()

    this.setupLights()
    this.createGround()
    this.createInjectionMachine()
    this.createGridHelper()

    window.addEventListener('resize', this.onResize.bind(this))
    this.renderer.domElement.addEventListener('click', this.onCanvasClick.bind(this))
    this.renderer.domElement.addEventListener('mousemove', this.onCanvasMouseMove.bind(this))
    
    this.animate()
  }

  setupLights() {
    const ambientLight = new THREE.AmbientLight(0x404060, 0.4)
    this.scene.add(ambientLight)

    const mainLight = new THREE.DirectionalLight(0xffffff, 1)
    mainLight.position.set(10, 15, 8)
    mainLight.castShadow = true
    mainLight.shadow.mapSize.width = 2048
    mainLight.shadow.mapSize.height = 2048
    mainLight.shadow.camera.near = 0.5
    mainLight.shadow.camera.far = 50
    mainLight.shadow.camera.left = -15
    mainLight.shadow.camera.right = 15
    mainLight.shadow.camera.top = 15
    mainLight.shadow.camera.bottom = -15
    this.scene.add(mainLight)

    const fillLight = new THREE.DirectionalLight(0x6080ff, 0.3)
    fillLight.position.set(-8, 5, -5)
    this.scene.add(fillLight)

    const rimLight = new THREE.DirectionalLight(0xff8040, 0.2)
    rimLight.position.set(0, 5, -10)
    this.scene.add(rimLight)

    const pointLight1 = new THREE.PointLight(0x00aaff, 0.5, 10)
    pointLight1.position.set(-3, 3, 3)
    this.scene.add(pointLight1)

    const pointLight2 = new THREE.PointLight(0xff6600, 0.3, 10)
    pointLight2.position.set(3, 4, -3)
    this.scene.add(pointLight2)
  }

  createGround() {
    const groundGeometry = new THREE.PlaneGeometry(50, 50)
    const groundMaterial = new THREE.MeshStandardMaterial({
      color: 0x1a1f2e,
      roughness: 0.9,
      metalness: 0.1
    })
    const ground = new THREE.Mesh(groundGeometry, groundMaterial)
    ground.rotation.x = -Math.PI / 2
    ground.receiveShadow = true
    this.scene.add(ground)

    const gridHelper = new THREE.GridHelper(40, 40, 0x2a3450, 0x1a2030)
    gridHelper.position.y = 0.01
    this.scene.add(gridHelper)
  }

  createGridHelper() {
  }

  createInjectionMachine() {
    this.machine = new THREE.Group()
    this.machine.position.y = 0

    const baseMaterial = new THREE.MeshStandardMaterial({
      color: 0x3a4050,
      roughness: 0.6,
      metalness: 0.4
    })

    const darkMetalMaterial = new THREE.MeshStandardMaterial({
      color: 0x2a3040,
      roughness: 0.5,
      metalness: 0.6
    })

    const baseGeometry = new THREE.BoxGeometry(8, 1, 4)
    const base = new THREE.Mesh(baseGeometry, baseMaterial)
    base.position.y = 0.5
    base.castShadow = true
    base.receiveShadow = true
    this.machine.add(base)

    const legGeometry = new THREE.BoxGeometry(0.4, 1, 0.4)
    const legPositions = [
      [-3.5, 0.5, 1.5], [3.5, 0.5, 1.5],
      [-3.5, 0.5, -1.5], [3.5, 0.5, -1.5]
    ]
    legPositions.forEach(pos => {
      const leg = new THREE.Mesh(legGeometry, darkMetalMaterial)
      leg.position.set(pos[0], pos[1] - 0.5, pos[2])
      leg.castShadow = true
      this.machine.add(leg)
    })

    this.createInjectionUnit()
    this.createClampUnit()
    this.createHydraulicUnit()
    this.createControlPanel()

    this.scene.add(this.machine)
  }

  createInjectionUnit() {
    const injectionGroup = new THREE.Group()
    injectionGroup.position.set(2, 1, 0)

    const barrelMaterial = new THREE.MeshStandardMaterial({
      color: 0x4a5060,
      roughness: 0.4,
      metalness: 0.7
    })

    const barrelGeometry = new THREE.CylinderGeometry(0.5, 0.5, 5, 32)
    const barrel = new THREE.Mesh(barrelGeometry, barrelMaterial)
    barrel.rotation.z = Math.PI / 2
    barrel.position.set(0, 1.5, 0)
    barrel.castShadow = true
    injectionGroup.add(barrel)

    const barrelZone1 = new THREE.Mesh(
      new THREE.CylinderGeometry(0.52, 0.52, 1.2, 32),
      new THREE.MeshStandardMaterial({
        color: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_barrel_1, this.minTemp, this.maxTemp)),
        roughness: 0.3,
        metalness: 0.8,
        emissive: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_barrel_1, this.minTemp, this.maxTemp)),
        emissiveIntensity: 0.15
      })
    )
    barrelZone1.rotation.z = Math.PI / 2
    barrelZone1.position.set(-1.5, 1.5, 0)
    barrelZone1.castShadow = true
    injectionGroup.add(barrelZone1)
    this.temperatureZones.temp_barrel_1 = barrelZone1

    const barrelZone2 = new THREE.Mesh(
      new THREE.CylinderGeometry(0.52, 0.52, 1.2, 32),
      new THREE.MeshStandardMaterial({
        color: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_barrel_2, this.minTemp, this.maxTemp)),
        roughness: 0.3,
        metalness: 0.8,
        emissive: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_barrel_2, this.minTemp, this.maxTemp)),
        emissiveIntensity: 0.15
      })
    )
    barrelZone2.rotation.z = Math.PI / 2
    barrelZone2.position.set(-0.3, 1.5, 0)
    barrelZone2.castShadow = true
    injectionGroup.add(barrelZone2)
    this.temperatureZones.temp_barrel_2 = barrelZone2

    const barrelZone3 = new THREE.Mesh(
      new THREE.CylinderGeometry(0.52, 0.52, 1.2, 32),
      new THREE.MeshStandardMaterial({
        color: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_barrel_3, this.minTemp, this.maxTemp)),
        roughness: 0.3,
        metalness: 0.8,
        emissive: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_barrel_3, this.minTemp, this.maxTemp)),
        emissiveIntensity: 0.15
      })
    )
    barrelZone3.rotation.z = Math.PI / 2
    barrelZone3.position.set(0.9, 1.5, 0)
    barrelZone3.castShadow = true
    injectionGroup.add(barrelZone3)
    this.temperatureZones.temp_barrel_3 = barrelZone3

    const nozzleGeometry = new THREE.ConeGeometry(0.25, 0.6, 32)
    const nozzle = new THREE.Mesh(
      nozzleGeometry,
      new THREE.MeshStandardMaterial({
        color: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_nozzle, this.minTemp, this.maxTemp)),
        roughness: 0.2,
        metalness: 0.9,
        emissive: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_nozzle, this.minTemp, this.maxTemp)),
        emissiveIntensity: 0.2
      })
    )
    nozzle.rotation.z = -Math.PI / 2
    nozzle.position.set(2.8, 1.5, 0)
    nozzle.castShadow = true
    injectionGroup.add(nozzle)
    this.temperatureZones.temp_nozzle = nozzle

    const hopperGeometry = new THREE.CylinderGeometry(0.5, 0.3, 0.8, 32)
    const hopperMaterial = new THREE.MeshStandardMaterial({
      color: 0x5a6070,
      roughness: 0.5,
      metalness: 0.5
    })
    const hopper = new THREE.Mesh(hopperGeometry, hopperMaterial)
    hopper.position.set(-0.5, 2.4, 0)
    hopper.castShadow = true
    injectionGroup.add(hopper)

    const hopperTopGeometry = new THREE.CylinderGeometry(0.7, 0.5, 0.3, 32)
    const hopperTop = new THREE.Mesh(hopperTopGeometry, hopperMaterial)
    hopperTop.position.set(-0.5, 2.95, 0)
    hopperTop.castShadow = true
    injectionGroup.add(hopperTop)

    const injectionBaseGeometry = new THREE.BoxGeometry(1.5, 1, 1.2)
    const injectionBase = new THREE.Mesh(injectionBaseGeometry, 
      new THREE.MeshStandardMaterial({
        color: 0x3a4050,
        roughness: 0.6,
        metalness: 0.4
      })
    )
    injectionBase.position.set(-2, 0.5, 0)
    injectionBase.castShadow = true
    injectionBase.receiveShadow = true
    injectionGroup.add(injectionBase)

    this.vibrationComponents.vibration_injection_unit = injectionGroup
    this.vibrationBasePositions.vibration_injection_unit = {
      x: injectionGroup.position.x,
      y: injectionGroup.position.y,
      z: injectionGroup.position.z
    }

    this.machine.add(injectionGroup)
  }

  createClampUnit() {
    const clampGroup = new THREE.Group()
    clampGroup.position.set(-2.5, 1, 0)

    const fixedPlatenGeometry = new THREE.BoxGeometry(0.3, 2, 2)
    const platenMaterial = new THREE.MeshStandardMaterial({
      color: 0x5a6070,
      roughness: 0.4,
      metalness: 0.6
    })
    
    const fixedPlaten = new THREE.Mesh(fixedPlatenGeometry, platenMaterial)
    fixedPlaten.position.set(0, 1, 0)
    fixedPlaten.castShadow = true
    clampGroup.add(fixedPlaten)

    const movablePlaten = new THREE.Mesh(fixedPlatenGeometry, platenMaterial)
    movablePlaten.position.set(1.8, 1, 0)
    movablePlaten.castShadow = true
    clampGroup.add(movablePlaten)

    const moldFrontGeometry = new THREE.BoxGeometry(0.6, 1.2, 1.2)
    const moldFront = new THREE.Mesh(
      moldFrontGeometry,
      new THREE.MeshStandardMaterial({
        color: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_mold_1, this.minTemp, this.maxTemp)),
        roughness: 0.3,
        metalness: 0.7,
        emissive: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_mold_1, this.minTemp, this.maxTemp)),
        emissiveIntensity: 0.1
      })
    )
    moldFront.position.set(0.45, 1, 0)
    moldFront.castShadow = true
    clampGroup.add(moldFront)
    this.temperatureZones.temp_mold_1 = moldFront

    const moldBack = new THREE.Mesh(
      moldFrontGeometry,
      new THREE.MeshStandardMaterial({
        color: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_mold_2, this.minTemp, this.maxTemp)),
        roughness: 0.3,
        metalness: 0.7,
        emissive: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_mold_2, this.minTemp, this.maxTemp)),
        emissiveIntensity: 0.1
      })
    )
    moldBack.position.set(1.35, 1, 0)
    moldBack.castShadow = true
    clampGroup.add(moldBack)
    this.temperatureZones.temp_mold_2 = moldBack

    const tieBarGeometry = new THREE.CylinderGeometry(0.06, 0.06, 2.5, 16)
    const tieBarMaterial = new THREE.MeshStandardMaterial({
      color: 0x707888,
      roughness: 0.3,
      metalness: 0.8
    })
    
    const tieBarPositions = [
      [0, 1.8, 0.8], [0, 1.8, -0.8],
      [0, 0.2, 0.8], [0, 0.2, -0.8]
    ]
    tieBarPositions.forEach(pos => {
      const tieBar = new THREE.Mesh(tieBarGeometry, tieBarMaterial)
      tieBar.rotation.z = Math.PI / 2
      tieBar.position.set(pos[0] + 1.2, pos[1], pos[2])
      tieBar.castShadow = true
      clampGroup.add(tieBar)
    })

    const clampCylinderGeometry = new THREE.CylinderGeometry(0.25, 0.25, 1, 32)
    const clampCylinder = new THREE.Mesh(clampCylinderGeometry, 
      new THREE.MeshStandardMaterial({
        color: 0x4a5060,
        roughness: 0.4,
        metalness: 0.6
      })
    )
    clampCylinder.rotation.z = Math.PI / 2
    clampCylinder.position.set(-0.8, 1, 0)
    clampCylinder.castShadow = true
    clampGroup.add(clampCylinder)

    const clampBaseGeometry = new THREE.BoxGeometry(1.2, 1, 1.5)
    const clampBase = new THREE.Mesh(clampBaseGeometry, 
      new THREE.MeshStandardMaterial({
        color: 0x3a4050,
        roughness: 0.6,
        metalness: 0.4
      })
    )
    clampBase.position.set(-0.3, -0.5, 0)
    clampBase.castShadow = true
    clampBase.receiveShadow = true
    clampGroup.add(clampBase)

    this.vibrationComponents.vibration_clamp_unit = clampGroup
    this.vibrationBasePositions.vibration_clamp_unit = {
      x: clampGroup.position.x,
      y: clampGroup.position.y,
      z: clampGroup.position.z
    }

    this.machine.add(clampGroup)
  }

  createHydraulicUnit() {
    const hydraulicGroup = new THREE.Group()
    hydraulicGroup.position.set(0, 1, -1.8)

    const tankGeometry = new THREE.BoxGeometry(2, 1, 0.8)
    const tank = new THREE.Mesh(
      tankGeometry,
      new THREE.MeshStandardMaterial({
        color: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_hydraulic_oil, this.minTemp, this.maxTemp)),
        roughness: 0.5,
        metalness: 0.5,
        emissive: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_hydraulic_oil, this.minTemp, this.maxTemp)),
        emissiveIntensity: 0.08
      })
    )
    tank.position.set(0, 0.5, 0)
    tank.castShadow = true
    tank.receiveShadow = true
    hydraulicGroup.add(tank)
    this.temperatureZones.temp_hydraulic_oil = tank

    const pumpGeometry = new THREE.CylinderGeometry(0.2, 0.2, 0.5, 32)
    const pumpMaterial = new THREE.MeshStandardMaterial({
      color: 0x5a6070,
      roughness: 0.4,
      metalness: 0.6
    })
    const pump = new THREE.Mesh(pumpGeometry, pumpMaterial)
    pump.position.set(0.8, 1.2, 0)
    pump.castShadow = true
    hydraulicGroup.add(pump)

    const motorGeometry = new THREE.CylinderGeometry(0.25, 0.25, 0.8, 32)
    const motor = new THREE.Mesh(
      motorGeometry,
      new THREE.MeshStandardMaterial({
        color: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_motor, this.minTemp, this.maxTemp)),
        roughness: 0.4,
        metalness: 0.5,
        emissive: new THREE.Color(getTemperatureColorHex(this.temperatureData.temp_motor, this.minTemp, this.maxTemp)),
        emissiveIntensity: 0.1
      })
    )
    motor.rotation.x = Math.PI / 2
    motor.position.set(-0.6, 1.2, 0)
    motor.castShadow = true
    hydraulicGroup.add(motor)
    this.temperatureZones.temp_motor = motor

    const fanGeometry = new THREE.CylinderGeometry(0.15, 0.15, 0.1, 16)
    const fan = new THREE.Mesh(fanGeometry, pumpMaterial)
    fan.rotation.x = Math.PI / 2
    fan.position.set(-1.05, 1.2, 0)
    fan.castShadow = true
    hydraulicGroup.add(fan)

    this.vibrationComponents.vibration_hydraulic_pump = pump
    this.vibrationBasePositions.vibration_hydraulic_pump = {
      x: pump.position.x,
      y: pump.position.y,
      z: pump.position.z
    }

    this.vibrationComponents.vibration_motor = motor
    this.vibrationBasePositions.vibration_motor = {
      x: motor.position.x,
      y: motor.position.y,
      z: motor.position.z
    }

    this.machine.add(hydraulicGroup)
  }

  createControlPanel() {
    const panelGroup = new THREE.Group()
    panelGroup.position.set(3, 1, 1.5)

    const panelGeometry = new THREE.BoxGeometry(0.1, 1.2, 0.8)
    const panelMaterial = new THREE.MeshStandardMaterial({
      color: 0x2a3040,
      roughness: 0.7,
      metalness: 0.3
    })
    const panel = new THREE.Mesh(panelGeometry, panelMaterial)
    panel.position.set(0, 0.6, 0)
    panel.castShadow = true
    panelGroup.add(panel)

    const screenGeometry = new THREE.BoxGeometry(0.02, 0.5, 0.6)
    const screenMaterial = new THREE.MeshStandardMaterial({
      color: 0x00aaff,
      emissive: 0x0066aa,
      emissiveIntensity: 0.5
    })
    const screen = new THREE.Mesh(screenGeometry, screenMaterial)
    screen.position.set(0.06, 0.8, 0)
    panelGroup.add(screen)

    const buttonGeometry = new THREE.CylinderGeometry(0.03, 0.03, 0.02, 16)
    const buttonColors = [0x00ff00, 0xff0000, 0xffff00, 0x00aaff]
    for (let i = 0; i < 4; i++) {
      const button = new THREE.Mesh(buttonGeometry, 
        new THREE.MeshStandardMaterial({
          color: buttonColors[i],
          emissive: buttonColors[i],
          emissiveIntensity: 0.3
        })
      )
      button.rotation.x = Math.PI / 2
      button.position.set(0.07, 0.35, -0.25 + i * 0.15)
      panelGroup.add(button)
    }

    const standGeometry = new THREE.BoxGeometry(0.15, 1, 0.15)
    const stand = new THREE.Mesh(standGeometry, panelMaterial)
    stand.position.set(0, -0.5, 0)
    stand.castShadow = true
    panelGroup.add(stand)

    this.machine.add(panelGroup)
  }

  updateTemperatureData(tempData) {
    this.temperatureData = { ...this.temperatureData, ...tempData }
    
    for (const [sensorId, temperature] of Object.entries(tempData)) {
      if (this.temperatureZones[sensorId]) {
        const colorHex = getTemperatureColorHex(temperature, this.minTemp, this.maxTemp)
        const color = new THREE.Color(colorHex)
        
        const material = this.temperatureZones[sensorId].material
        material.color.copy(color)
        material.emissive.copy(color)
        
        const intensity = 0.1 + ((temperature - this.minTemp) / (this.maxTemp - this.minTemp)) * 0.25
        material.emissiveIntensity = intensity
      }
    }
  }

  updateVibrationData(vibData) {
    this.vibrationData = { ...this.vibrationData, ...vibData }
  }

  updatePlaybackData(sensors) {
    if (!sensors) return
    
    const tempData = {}
    const vibData = {}
    
    for (const [sensorId, sensor] of Object.entries(sensors)) {
      if (sensorId.startsWith('temp_') && sensor.value !== undefined) {
        tempData[sensorId] = sensor.value
      }
      if (sensorId.startsWith('vibration_') && sensor.value !== undefined) {
        vibData[sensorId] = sensor.value
      }
    }
    
    if (Object.keys(tempData).length > 0) {
      this.updateTemperatureData(tempData)
    }
    if (Object.keys(vibData).length > 0) {
      this.updateVibrationData(vibData)
    }
  }

  applyVibration(time) {
    for (const [sensorId, component] of Object.entries(this.vibrationComponents)) {
      if (!component || !this.vibrationBasePositions[sensorId]) continue
      
      const vibrationValue = this.vibrationData[sensorId] || 0
      const intensity = (vibrationValue / this.maxVibration) * this.vibrationIntensity
      
      const basePos = this.vibrationBasePositions[sensorId]
      const freq = sensorId.includes('motor') ? 50 : sensorId.includes('pump') ? 30 : 15
      
      const offsetX = Math.sin(time * freq + sensorId.length) * intensity
      const offsetY = Math.cos(time * freq * 0.7 + sensorId.length * 2) * intensity * 0.6
      const offsetZ = Math.sin(time * freq * 1.3 + sensorId.length * 1.5) * intensity * 0.4
      
      component.position.x = basePos.x + offsetX
      component.position.y = basePos.y + offsetY
      component.position.z = basePos.z + offsetZ
    }
  }

  onResize() {
    const width = this.container.clientWidth
    const height = this.container.clientHeight

    this.camera.aspect = width / height
    this.camera.updateProjectionMatrix()
    this.renderer.setSize(width, height)
  }

  animate() {
    this.animationId = requestAnimationFrame(this.animate.bind(this))
    
    const delta = this.clock.getDelta()
    const time = this.clock.getElapsedTime()

    if (this.temperatureZones.temp_hydraulic_oil) {
      const pulse = 0.02 * Math.sin(time * 2)
      this.temperatureZones.temp_hydraulic_oil.material.emissiveIntensity = 
        0.08 + pulse + ((this.temperatureData.temp_hydraulic_oil - this.minTemp) / (this.maxTemp - this.minTemp)) * 0.1
    }

    this.applyVibration(time)

    if (this.autoRotate && this.controls) {
      this.controls.autoRotate = true
    }

    this.controls.update()
    this.renderer.render(this.scene, this.camera)
  }

  onCanvasClick(event) {
    if (!this.onZoneClick) return
    
    const rect = this.renderer.domElement.getBoundingClientRect()
    this.mouse.x = ((event.clientX - rect.left) / rect.width) * 2 - 1
    this.mouse.y = -((event.clientY - rect.top) / rect.height) * 2 + 1
    
    this.raycaster.setFromCamera(this.mouse, this.camera)
    
    const meshes = Object.values(this.temperatureZones)
    const intersects = this.raycaster.intersectObjects(meshes, false)
    
    if (intersects.length > 0) {
      const clickedMesh = intersects[0].object
      for (const [sensorId, mesh] of Object.entries(this.temperatureZones)) {
        if (mesh === clickedMesh) {
          this.onZoneClick({
            sensorId,
            sensorName: this.sensorNames[sensorId] || sensorId,
            temperature: this.temperatureData[sensorId]
          })
          break
        }
      }
    }
  }

  onCanvasMouseMove(event) {
    const rect = this.renderer.domElement.getBoundingClientRect()
    this.mouse.x = ((event.clientX - rect.left) / rect.width) * 2 - 1
    this.mouse.y = -((event.clientY - rect.top) / rect.height) * 2 + 1
    
    this.raycaster.setFromCamera(this.mouse, this.camera)
    
    const meshes = Object.values(this.temperatureZones)
    const intersects = this.raycaster.intersectObjects(meshes, false)
    
    if (intersects.length > 0) {
      this.renderer.domElement.style.cursor = 'pointer'
    } else {
      this.renderer.domElement.style.cursor = 'default'
    }
  }

  setAutoRotate(enable) {
    this.autoRotate = enable
    if (this.controls) {
      this.controls.autoRotate = enable
    }
  }

  dispose() {
    if (this.animationId) {
      cancelAnimationFrame(this.animationId)
      this.animationId = null
    }
    
    window.removeEventListener('resize', this._onResize || this.onResize)
    if (this.renderer && this.renderer.domElement) {
      this.renderer.domElement.removeEventListener('click', this._onCanvasClick || this.onCanvasClick)
      this.renderer.domElement.removeEventListener('mousemove', this._onCanvasMouseMove || this.onCanvasMouseMove)
    }
    
    if (this.renderer) {
      this.renderer.dispose()
      if (this.renderer.domElement && this.container) {
        this.container.removeChild(this.renderer.domElement)
      }
      this.renderer = null
    }
    
    if (this.controls) {
      this.controls.dispose()
      this.controls = null
    }
    
    this.scene = null
    this.camera = null
    this.machine = null
    this.temperatureZones = {}
  }
}
