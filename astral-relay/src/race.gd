extends Node3D

const FlightPath = preload("res://src/flight_path.gd")
const TrackView = preload("res://src/track_view.gd")
const ShipView = preload("res://src/ship_view.gd")
const RaceAudio = preload("res://src/race_audio.gd")
const RaceHud = preload("res://src/race_hud.gd")
const Flotsam = preload("res://src/race_objects.gd")

const SAVE_PATH := "user://pilot.cfg"
const BEST_KEY := "best_1_3"
const COURSE_SEED := 8317204
const ENABLE_BRANCHES := false
const START_SPEED := 73.0
const TOP_SPEED := 137.0
const BOOST_TIME := 3.2
const MAX_SHIELD := 3
const STEP := 1.0 / 120.0
const TURN_SPEED := 8.6
const TURN_ACCELERATION := 64.0
const TURN_BRAKE := 100.0
const JOYSTICK_TRAVEL := 0.16
const JOYSTICK_DEAD_ZONE := 0.012

enum State { MENU, FLIGHT, PAUSE, RESULTS }

var path := FlightPath.new(COURSE_SEED, ENABLE_BRANCHES)
var course := Node3D.new()
var track := TrackView.new()
var ship := ShipView.new()
var audio := RaceAudio.new()
var hud := RaceHud.new()
var objects := Flotsam.new()
var camera := Camera3D.new()
var ship_path := FlightPath.Sample.new()
var camera_path := FlightPath.Sample.new()
var aim_path := FlightPath.Sample.new()
var scratch_path := FlightPath.Sample.new()
var entity := FlightPath.Entity.new()
var next_obstacle := FlightPath.Entity.new()
var collected := {}
var keys: Dictionary[int, int] = {}
var joystick_touch := -1
var joystick_mouse := false
var joystick_origin := 0.0
var joystick_axis := 0.0
var state := State.MENU
var distance := 0.0
var speed := START_SPEED
var roll_position := 0.0
var turn_velocity := 0.0
var branch := 0
var shield := MAX_SHIELD
var stored_cells := 0
var boost := 0.0
var invulnerable := 0.0
var hit_kick := 0.0
var combo := 1
var chain := 0
var chain_time := 0.0
var bonus := 0
var best := 0
var elapsed := 0.0
var accumulator := 0.0
var hud_clock := 0.0
var ambient_clock := 0.0
var viewport_camera_ready := false
var route_message := ""
var route_time := 0.0
var muted := false
var external_music := false
var app_suspended := false


func _ready() -> void:
	_load_pilot()
	track.configure(path)
	add_child(course)
	course.add_child(track)
	var world := WorldEnvironment.new()
	world.environment = track.make_environment()
	add_child(world)
	course.add_child(objects)
	add_child(ship)
	add_child(camera)
	camera.current = true
	camera.fov = 58.0
	camera.near = 0.16
	camera.far = 490.0
	audio.set_muted(muted)
	audio.set_external_music(external_music)
	add_child(audio)
	add_child(hud)
	hud.launch_requested.connect(_launch)
	hud.pause_requested.connect(_pause)
	hud.resume_requested.connect(_resume)
	hud.mute_requested.connect(_toggle_mute)
	hud.music_requested.connect(_toggle_music)
	hud.menu_requested.connect(_go_to_menu)
	hud.set_muted(muted)
	hud.set_external_music(external_music)
	if OS.has_feature("android"):
		get_viewport().size_changed.connect(_fit_mobile_rendering)
		_fit_mobile_rendering()
	_go_to_menu()


func _fit_mobile_rendering() -> void:
	var size := get_window().size
	var pixels := maxf(1.0, float(size.x) * float(size.y))
	get_viewport().scaling_3d_scale = minf(1.0, sqrt(1440000.0 / pixels))


func _load_pilot() -> void:
	var file := ConfigFile.new()
	if file.load(SAVE_PATH) == OK:
		best = maxi(0, int(file.get_value("pilot", BEST_KEY, 0)))
		muted = bool(file.get_value("pilot", "muted", false))
		external_music = bool(file.get_value("pilot", "external_music", false))


func _save_pilot() -> void:
	var file := ConfigFile.new()
	file.load(SAVE_PATH)
	file.set_value("pilot", BEST_KEY, best)
	file.set_value("pilot", "muted", muted)
	file.set_value("pilot", "external_music", external_music)
	file.save(SAVE_PATH)


func _toggle_mute() -> void:
	muted = not muted
	audio.set_muted(muted)
	hud.set_muted(muted)
	_save_pilot()


func _toggle_music() -> void:
	external_music = not external_music
	audio.set_external_music(external_music)
	hud.set_external_music(external_music)
	_save_pilot()


func _reset(where: float) -> void:
	distance = where
	speed = START_SPEED
	roll_position = 0.0
	branch = 0
	shield = MAX_SHIELD
	stored_cells = 0
	boost = 0.0
	invulnerable = 0.0
	hit_kick = 0.0
	combo = 1
	chain = 0
	chain_time = 0.0
	bonus = 0
	elapsed = 0.0
	accumulator = 0.0
	hud_clock = 0.0
	viewport_camera_ready = false
	route_message = ""
	route_time = 0.0
	collected.clear()
	objects.clear_effects()
	_clear_controls()


func _go_to_menu() -> void:
	state = State.MENU
	_reset(2.0)
	audio.show_menu()
	hud.show_menu(best)


func _launch() -> void:
	_reset(0.0)
	state = State.FLIGHT
	audio.start_run()
	hud.show_run()
	_update_hud()


func _pause() -> void:
	if state != State.FLIGHT:
		return
	state = State.PAUSE
	accumulator = 0.0
	_clear_controls()
	audio.set_racing(false)
	hud.show_pause()


func _resume() -> void:
	if state != State.PAUSE or app_suspended:
		return
	state = State.FLIGHT
	_clear_controls()
	audio.set_racing(true)
	hud.show_run()
	_update_hud()


func _finish() -> void:
	state = State.RESULTS
	_clear_controls()
	audio.cue(RaceAudio.CRASH)
	audio.set_racing(false)
	var total := _score()
	var new_best := total > best
	if new_best:
		best = total
		_save_pilot()
	hud.show_result(total, best, distance, new_best)


func _notification(what: int) -> void:
	if not is_node_ready():
		return
	match what:
		NOTIFICATION_APPLICATION_PAUSED:
			app_suspended = true
			_pause()
			audio.set_paused(true)
		NOTIFICATION_APPLICATION_RESUMED:
			app_suspended = false
			audio.set_paused(false)
		NOTIFICATION_APPLICATION_FOCUS_OUT:
			_pause()
		NOTIFICATION_WM_GO_BACK_REQUEST:
			if state == State.FLIGHT:
				_pause()
			elif state == State.MENU:
				get_tree().quit()
			else:
				_go_to_menu()


func _clear_controls() -> void:
	keys.clear()
	joystick_touch = -1
	joystick_mouse = false
	joystick_axis = 0.0
	turn_velocity = 0.0


func _input(event: InputEvent) -> void:
	# Keep ownership of a steering gesture as it moves over HUD controls.
	if event is InputEventScreenDrag and event.index == joystick_touch:
		_move_joystick(event.position.x)
		get_viewport().set_input_as_handled()
	elif event is InputEventScreenTouch and not event.pressed and event.index == joystick_touch:
		joystick_touch = -1
		joystick_axis = 0.0
	elif event is InputEventMouseMotion and joystick_mouse and event.device != InputEvent.DEVICE_ID_EMULATION:
		_move_joystick(event.position.x)
		get_viewport().set_input_as_handled()
	elif event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT and not event.pressed:
		if joystick_mouse and event.device != InputEvent.DEVICE_ID_EMULATION:
			joystick_mouse = false
			joystick_axis = 0.0
	elif event is InputEventKey and not event.pressed:
		keys.erase(event.keycode)
	if event is InputEventKey and event.pressed and not event.echo and event.keycode == KEY_ESCAPE:
		if state == State.FLIGHT:
			_pause()
		elif state == State.PAUSE:
			_resume()
		elif state == State.RESULTS:
			_go_to_menu()
		get_viewport().set_input_as_handled()


func _unhandled_input(event: InputEvent) -> void:
	if event is InputEventKey and event.pressed and not event.echo:
		if event.keycode == KEY_ENTER or event.keycode == KEY_KP_ENTER:
			if state == State.MENU or state == State.RESULTS:
				_launch()
			elif state == State.PAUSE:
				_resume()
			return
		if state == State.FLIGHT:
			match event.keycode:
				KEY_LEFT, KEY_A, KEY_Q:
					keys[event.keycode] = -1
				KEY_RIGHT, KEY_D:
					keys[event.keycode] = 1
	if state != State.FLIGHT or joystick_touch >= 0 or joystick_mouse:
		return
	if event is InputEventScreenTouch and event.pressed:
		joystick_touch = event.index
		joystick_origin = event.position.x
	elif event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_LEFT \
			and event.device != InputEvent.DEVICE_ID_EMULATION:
		joystick_mouse = true
		joystick_origin = event.position.x


func _move_joystick(screen_x: float) -> void:
	var viewport := get_viewport().get_visible_rect()
	var displacement := screen_x - joystick_origin
	var dead_zone := maxf(1.0, viewport.size.y * JOYSTICK_DEAD_ZONE)
	var space := viewport.end.x - joystick_origin if displacement >= 0.0 else joystick_origin - viewport.position.x
	var travel := maxf(dead_zone * 3.0, minf(viewport.size.y * JOYSTICK_TRAVEL, space))
	var strength := clampf((absf(displacement) - dead_zone) / (travel - dead_zone), 0.0, 1.0)
	joystick_axis = signf(displacement) * strength * lerpf(0.65, 1.0, strength)


func _step_rotation(dt: float) -> void:
	var held := 0
	for keycode in keys:
		held += keys[keycode]
	var target_velocity := clampf(joystick_axis + float(signi(held)), -1.0, 1.0) * TURN_SPEED
	var braking := absf(target_velocity) < absf(turn_velocity) or target_velocity * turn_velocity < 0.0
	var acceleration := TURN_BRAKE if braking else TURN_ACCELERATION
	var next_velocity := move_toward(turn_velocity, target_velocity, acceleration * dt)
	roll_position = wrapf(roll_position + (turn_velocity + next_velocity) * 0.5 * dt,
		-FlightPath.SECTORS * 0.5, FlightPath.SECTORS * 0.5)
	turn_velocity = next_velocity


func _stopping_turn() -> float:
	return roll_position + turn_velocity * absf(turn_velocity) / (2.0 * TURN_BRAKE)


func _process(delta: float) -> void:
	ambient_clock += delta
	if state == State.FLIGHT:
		accumulator += minf(delta, 0.06)
		while accumulator >= STEP and state == State.FLIGHT:
			_step(STEP)
			accumulator -= STEP
		hud_clock -= delta
		if hud_clock <= 0.0 and state == State.FLIGHT:
			hud_clock = 0.065
			_update_hud()
	elif state == State.RESULTS:
		hit_kick = maxf(0.0, hit_kick - delta)
	if state != State.PAUSE:
		_draw_world(minf(delta, 0.052))


func _step(dt: float) -> void:
	elapsed += dt
	boost = maxf(0.0, boost - dt)
	invulnerable = maxf(0.0, invulnerable - dt)
	hit_kick = maxf(0.0, hit_kick - dt)
	route_time = maxf(0.0, route_time - dt)
	chain_time = maxf(0.0, chain_time - dt)
	if chain_time == 0.0:
		chain = 0
		combo = 1

	var target_speed := minf(TOP_SPEED, START_SPEED + elapsed * 1.38)
	if boost > 0.0:
		target_speed += 47.0
	if hit_kick > 0.0:
		target_speed *= 0.68
	speed = lerpf(speed, target_speed, 1.0 - exp(-5.2 * dt))
	var previous := distance
	distance += speed * dt

	_step_rotation(dt)
	if path.is_split(distance):
		if branch == 0:
			var side := FlightPath.sector_vector(roll_position).x
			branch = path.split_choice(distance, side * 4.0, 1)
			route_message = "←  FAILLE" if branch < 0 else "ORBITALE  →"
			route_time = 1.6
	else:
		branch = 0
	path.sample(distance, branch, ship_path)
	_step_entities(previous)


func _obstacle_ahead(reach: float) -> bool:
	var front := distance + FlightPath.WALL_HALF_DEPTH
	var first := maxi(FlightPath.FIRST_WALL_ROW, floori(front / FlightPath.ROW_DISTANCE) + 1)
	var last := floori((front + reach) / FlightPath.ROW_DISTANCE)
	for row in range(first, last + 1):
		var look_branch := branch
		if look_branch == 0 and path.has_separate_entities(row * FlightPath.ROW_DISTANCE):
			look_branch = path.split_choice(distance, FlightPath.sector_vector(roll_position).x * 4.0, 1)
		path.obstacle(row, look_branch, next_obstacle)
		if next_obstacle.type == FlightPath.WALL:
			return true
	return false


func _step_entities(previous: float) -> void:
	var first := maxi(0, floori(previous / FlightPath.ROW_DISTANCE))
	var last := floori((distance + FlightPath.WALL_HALF_DEPTH) / FlightPath.ROW_DISTANCE)
	for row in range(first, last + 1):
		path.obstacle(row, branch, entity)
		var wall_front := entity.distance - FlightPath.WALL_HALF_DEPTH
		if entity.type == FlightPath.WALL and wall_front > previous and wall_front <= distance:
			if entity.covers(roll_position, FlightPath.WALL_MARGIN):
				if invulnerable <= 0.0:
					_take_hit()
					if state != State.FLIGHT:
						return
			else:
				_gain(95)
		path.pickup(row, branch, entity)
		if entity.type != FlightPath.NONE and entity.distance > previous and entity.distance <= distance:
			if absf(wrapf(roll_position - entity.sector, -FlightPath.SECTORS * 0.5, FlightPath.SECTORS * 0.5)) < 0.43:
				collected[_pickup_key(row, entity.branch)] = true
				objects.burst(_entity_position(entity), 1 if entity.type == FlightPath.ENERGY else 2)
				if entity.type == FlightPath.BOOST:
					_trigger_boost()
					_gain(230)
				else:
					_collect_energy()

	var old_row := first - 4
	if old_row >= 0 and distance >= (first + 1) * FlightPath.ROW_DISTANCE:
		for lane in [-1, 0, 1]:
			collected.erase(_pickup_key(old_row, lane))


func _collect_energy() -> void:
	_gain(105)
	stored_cells += 1
	if stored_cells >= 3:
		stored_cells = 0
		shield = mini(shield + 1, MAX_SHIELD)
		_trigger_boost()
	else:
		audio.cue(RaceAudio.PICKUP)


func _trigger_boost() -> void:
	boost = BOOST_TIME
	audio.cue(RaceAudio.BOOST)


func _take_hit() -> void:
	shield -= 1
	chain_time = 0.0
	chain = 0
	combo = 1
	boost = 0.0
	hit_kick = 0.42
	invulnerable = 1.05
	var offset := FlightPath.sector_vector(roll_position) * ship_path.radius_y * FlightPath.FLIGHT_RADIUS
	objects.burst(Vector3(ship_path.x + offset.x, ship_path.y + offset.y, -distance), 0)
	if shield <= 0:
		_finish()
	else:
		audio.cue(RaceAudio.HIT)


func _gain(amount: int) -> void:
	chain += 1
	combo = clampi(1 + chain / 2, 1, 5)
	chain_time = 5.0
	bonus += amount * combo


func _score() -> int:
	return floori(distance * 1.5) + bonus


func _pickup_key(row: int, lane: int) -> int:
	return row * 3 + lane + 1


func _entity_position(item: FlightPath.Entity) -> Vector3:
	path.sample(item.distance, item.branch, scratch_path)
	var offset := FlightPath.sector_vector(item.sector) * scratch_path.radius_y * FlightPath.FLIGHT_RADIUS
	return Vector3(scratch_path.x + offset.x, scratch_path.y + offset.y, -item.distance)


func _update_hud() -> void:
	var hint := ""
	var wall_ahead := _obstacle_ahead(speed * 2.45)
	if wall_ahead:
		var correction := FlightPath.safe_rotation(_stopping_turn(), next_obstacle)
		if correction == 0:
			hint = "PASSAGE LIBRE"
		else:
			hint = "TOURNE À DROITE  →" if correction > 0.0 else "←  TOURNE À GAUCHE"
	elif boost > 0.0:
		hint = "SURVITESSE"
	elif route_time > 0.0:
		hint = route_message
	elif branch == 0 and path.is_split(distance + 115.0):
		hint = "←  FAILLE  /  ORBITALE  →"
	var charge := boost / BOOST_TIME if boost > 0.0 else stored_cells / 3.0
	hud.update_run(speed * 3.6, _score(), shield / float(MAX_SHIELD), charge, distance, hint, combo, boost > 0.0)
	hud.update_wall(next_obstacle.sector, next_obstacle.span if wall_ahead else 0)


func _draw_world(dt: float) -> void:
	var render_distance := distance
	if state == State.FLIGHT:
		render_distance += speed * accumulator
	elif state == State.MENU:
		render_distance += sin(ambient_clock * 0.64) * 2.0
	path.sample(render_distance, branch, ship_path)
	track.update_track(render_distance, branch)
	var render_offset := Vector2(0, -ship_path.radius_y * FlightPath.FLIGHT_RADIUS)
	var roll := roll_position + turn_velocity * accumulator
	if state == State.MENU:
		roll = sin(ambient_clock * 0.64) * 0.58
		render_offset = Vector2(1.4 + sin(ambient_clock * 1.05) * 0.38, 0.74 + sin(ambient_clock * 1.6) * 0.21)
	var center := Vector3(ship_path.x, ship_path.y, -render_distance)
	var rotation := Basis(Vector3.BACK, -roll * FlightPath.SECTOR_ANGLE)
	course.transform = Transform3D(rotation, center - rotation * center)
	hud.update_rotation(roll)
	ship.position = center + Vector3(render_offset.x, render_offset.y, 0)
	var ship_alive := state != State.RESULTS and (invulnerable < 0.85 or int(ambient_clock * 33.0) % 2 == 0)
	ship.animate(dt, 1.0 if boost > 0.0 else clampf(speed / 170.0, 0.42, 0.92), Vector2.ZERO, false, ship_alive)
	_update_camera(render_distance, render_offset, dt)
	_draw_entities(render_distance)
	objects.advance(dt, render_distance, speed, boost > 0.0, state == State.FLIGHT, course.to_local(camera.position))


func _update_camera(where: float, relative_ship: Vector2, dt: float) -> void:
	path.sample(where - 11.5, branch, camera_path)
	path.sample(where + 28.0, branch, aim_path)
	var shake := hit_kick * hit_kick * 2.5
	var base := course.transform * Vector3(camera_path.x, camera_path.y, -where + 11.5)
	base.y += 3.15
	base.x += relative_ship.x * 0.58 + sin(ambient_clock * 83.0) * shake
	base.y += relative_ship.y * 0.55 + cos(ambient_clock * 75.0) * shake
	var ahead := course.transform * Vector3(aim_path.x, aim_path.y, -where - 26.0)
	var target := Vector3(lerpf(ship_path.x, ahead.x, 0.42), lerpf(ship_path.y, ahead.y, 0.36) + 0.75, ahead.z)
	target.x += relative_ship.x * 0.24
	target.y += relative_ship.y * 0.20
	if state == State.MENU:
		base.x -= 2.0
		target.x -= 3.25
	if not viewport_camera_ready:
		camera.position = base
		viewport_camera_ready = true
	else:
		camera.position.x = lerpf(camera.position.x, base.x, 1.0 - exp(-12.0 * dt))
		camera.position.y = lerpf(camera.position.y, base.y, 1.0 - exp(-12.0 * dt))
		camera.position.z = base.z
	camera.look_at(target, Vector3.UP)
	var desired_fov := 59.0 + clampf((speed - START_SPEED) * 0.085, 0.0, 8.0)
	camera.fov = lerpf(camera.fov, desired_fov, 1.0 - exp(-4.0 * dt))


func _draw_entities(where: float) -> void:
	objects.begin_entities()
	var first_row := maxi(0, floori((where - 12.0) / FlightPath.ROW_DISTANCE))
	var last_row := floori((where + 280.0) / FlightPath.ROW_DISTANCE) + 1
	for row in range(first_row, last_row + 1):
		_draw_row(row, -1)
		if path.has_separate_entities(row * FlightPath.ROW_DISTANCE):
			_draw_row(row, 1, true)
	objects.end_entities()


func _draw_row(row: int, lane: int, skip_common := false) -> void:
	path.pickup(row, lane, entity)
	if entity.type != FlightPath.NONE and (not skip_common or entity.branch != 0) \
			and not collected.has(_pickup_key(row, entity.branch)):
		objects.put_pickup(entity.type, _entity_position(entity), row, ambient_clock)
