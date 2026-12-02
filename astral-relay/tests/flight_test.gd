extends SceneTree

const Rules = preload("res://src/flight_path.gd")

var failures := 0


func _initialize() -> void:
	call_deferred("_run")


func _check(condition: bool, message: String) -> void:
	if not condition:
		failures += 1
		printerr(message)


func _run() -> void:
	_check_course()
	var game = load("res://main.tscn").instantiate()
	root.add_child(game)
	game.set_process(false)
	game.best = 2147483647
	game._launch()
	game._draw_world(0.016)
	var start_ship: Vector3 = game.ship.position
	_check_joystick(game)
	game._launch()
	_hold_turn(1)
	_rotate_for(game, 15)
	game._draw_world(0.016)
	_check(game.roll_position > 0.3 and game.roll_position < 0.8 and game.turn_velocity > 0.0,
		"A short drag must yield a continuous partial rotation")
	_check(game.course.basis.is_equal_approx(Basis(Vector3.BACK, -game.roll_position * Rules.SECTOR_ANGLE)),
		"The tunnel should roll with the integrated angle")
	_check(game.ship.position.is_equal_approx(start_ship) and game.ship.basis.is_equal_approx(Basis.IDENTITY)
		and is_zero_approx(game.camera.basis.x.y), "The ship and camera must keep their horizontal orientation")
	_check_wall_mesh(game)

	var release_position: float = game.roll_position
	_touch(false)
	game._step_rotation(game.STEP)
	_check(game.roll_position > release_position and game.turn_velocity < 8.0, "Release should brake with a short coast")
	_rotate_for(game, 30)
	var stopped: float = game.roll_position
	game._step_rotation(game.STEP)
	_check(game.turn_velocity == 0.0 and game.roll_position == stopped and absf(stopped - roundf(stopped)) > 0.10,
		"Release must settle at a fractional angle without snapping to a sector")

	var swept := 0.0
	_hold_turn(-1)
	for frame in 195:
		var previous: float = game.roll_position
		game._step_rotation(game.STEP)
		swept += wrapf(game.roll_position - previous, -6.0, 6.0)
	_check(swept < -12.0, "Holding an off-center drag must be able to complete a full revolution")
	_drag(root.get_visible_rect().get_center().x + root.get_visible_rect().size.y * 0.20)
	_rotate_for(game, 25)
	_check(game.turn_velocity > 0.0, "Dragging across the contact point should reverse the ongoing rotation")
	_touch(false)

	game._launch()
	_fly_to(game, 110.0)
	game._update_hud()
	_check(game.stored_cells == 1, "The starting sector should contain the first cell")
	_check(game.hud._route_hint == "TOURNE À DROITE  →", "The first wall should identify a safe direction well in advance")
	_fly_to(game, 273.0)
	_check(game.shield == game.MAX_SHIELD - 1, "Hitting the wall in a blocked sector should cost one shield point")

	game._launch()
	_fly_to(game, 216.0)
	_hold_turn(1)
	_fly_to(game, 236.0)
	_touch(false)
	_fly_to(game, 273.0)
	_check(game.shield == game.MAX_SHIELD, "A short right hold should clear the first wall")
	_hold_turn(-1)
	game._pause()
	_drag(root.get_visible_rect().size.x * 0.15)
	_check(game.joystick_touch == -1 and game.joystick_axis == 0.0 and game.turn_velocity == 0.0
		and game.state == game.State.PAUSE, "Pause must release the joystick even if the finger stays on screen")
	_touch(false)
	game._resume()

	game._launch()
	_check_delayed_reactions(game)
	_check(game.state == game.State.FLIGHT and game.shield == game.MAX_SHIELD,
		"Reacting to each wall after 0.75 seconds should leave all shields through a 12 km run")
	_check(game.distance >= 12000.0 and game.speed >= game.TOP_SPEED, "The original top speed must be maintained")
	game.queue_free()
	await process_frame
	print("Astral Relay flight tests: %d failures" % failures)
	quit(failures)


func _check_course() -> void:
	var path := Rules.new(8317204, false)
	var sample := Rules.Sample.new()
	var alternative := Rules.Sample.new()
	var hazard := Rules.Entity.new()
	var pickup := Rules.Entity.new()
	var previous := 0.0
	var covered := 0
	var introductory_walls := 0
	var late_walls := 0
	var smallest_late_gap := INF
	var outdoor := false
	for row in range(500):
		var distance := row * Rules.ROW_DISTANCE
		path.sample(distance, -1, sample)
		path.sample(distance, 1, alternative)
		_check(not path.is_split(distance) and sample.branch_offset == 0.0 and sample.x == alternative.x,
			"The Android test should have one continuous route")
		outdoor = outdoor or sample.open >= 0.9
		path.obstacle(row, 0, hazard)
		path.pickup(row, 0, pickup)
		if hazard.type == Rules.WALL:
			_check(hazard.distance - previous >= 264.0 or previous == 0.0, "Even the hardest walls should leave time for another turn")
			_check(sample.open < 0.10 and hazard.span >= 2 and hazard.span <= 7 and pickup.type == Rules.NONE,
				"Each wall should fit a closed tunnel with a clear passage and its own row")
			if row < Rules.WALL_BAND_STARTS[1]:
				introductory_walls += 1
				_check(hazard.span <= 3 and (previous == 0.0 or hazard.distance - previous >= 360.0),
					"The first stretch should have short walls with more time between them")
			elif row >= Rules.WALL_BAND_STARTS[-1]:
				late_walls += 1
				smallest_late_gap = minf(smallest_late_gap, hazard.distance - previous)
				_check(hazard.span >= 6, "The final stretch should require narrower passages")
			for sector in Rules.SECTORS:
				if hazard.covers(sector):
					covered |= 1 << sector
				var angle := sector + 0.23
				var correction := Rules.safe_rotation(angle, hazard)
				_check(not hazard.covers(angle + correction, Rules.WALL_MARGIN) and absf(correction) < 4.0,
					"Every fractional angle must have a nearby safe direction")
			previous = hazard.distance
	_check(introductory_walls > 1 and late_walls > 3 and smallest_late_gap < 360.0,
		"Later walls should be both wider and more closely spaced")
	_check(outdoor and covered == (1 << Rules.SECTORS) - 1, "The route should use the entire circumference and retain open-space stretches")
	var branching_path := Rules.new(8317204, true)
	branching_path.sample(360.0, -1, sample)
	branching_path.sample(360.0, 1, alternative)
	_check(branching_path.is_split(360.0) and alternative.x - sample.x > 30.0, "Forks must remain available for future tuning")


func _check_wall_mesh(game: Node) -> void:
	var wall_distance := Rules.FIRST_WALL_ROW * Rules.ROW_DISTANCE
	var front := wall_distance - Rules.WALL_HALF_DEPTH
	var sample := Rules.Sample.new()
	game.path.sample(front, 0, sample)
	var instance: MeshInstance3D = game.track._chunks[floori(wall_distance / game.track.CHUNK_LENGTH)]
	var arrays: Array = instance.mesh.surface_get_arrays(1)
	var points: PackedVector3Array = arrays[Mesh.ARRAY_VERTEX]
	var colors: PackedColorArray = arrays[Mesh.ARRAY_COLOR]
	var inner_vertices := 0
	var shell_vertices := 0
	for index in points.size():
		var p := points[index] + instance.position
		if absf(p.z + front) > 0.002 or colors[index].r <= colors[index].b * 2.0:
			continue
		var radius := Vector2((p.x - sample.x) / sample.radius_x, (p.y - sample.y) / sample.radius_y).length()
		inner_vertices += int(absf(radius - 0.31) < 0.02)
		shell_vertices += int(absf(radius - 1.0) < 0.02)
	_check(inner_vertices > 0 and shell_vertices > 0, "The hazard must be a wall mesh joining the inner lip to the tunnel shell")


func _check_joystick(game: Node) -> void:
	var viewport := root.get_visible_rect()
	var anchor := viewport.size.x * 0.74
	var short_drag := viewport.size.y * 0.05
	_touch(true, anchor)
	_rotate_for(game, 24)
	_check(game.roll_position == 0.0 and game.turn_velocity == 0.0, "The contact point must start neutral on either side of the screen")
	_drag(anchor + viewport.size.y * 0.006)
	_check(game.joystick_axis == 0.0, "Tiny fingertip jitter should remain in the dead zone")
	_drag(anchor + short_drag)
	_rotate_for(game, 24)
	var slow: float = game.turn_velocity
	_drag(anchor + viewport.size.y * 0.12)
	_rotate_for(game, 24)
	var medium: float = game.turn_velocity
	_drag(anchor + viewport.size.y * 0.22)
	_rotate_for(game, 24)
	_check(slow > 0.0 and medium > slow * 1.8 and medium < game.TURN_SPEED
		and is_equal_approx(game.turn_velocity, game.TURN_SPEED), "Larger drags should produce proportionately faster steering")

	_touch(true, viewport.size.x * 0.3, 2)
	_drag(viewport.size.x * 0.1, 2)
	_touch(false, -1.0, 2)
	_check(game.joystick_touch == 1 and game.joystick_axis == 1.0, "An extra finger must not steal or release the active joystick")
	_drag(anchor, 1, 0.9)
	_rotate_for(game, 24)
	_check(game.joystick_axis == 0.0 and game.turn_velocity == 0.0,
		"Returning to the original horizontal coordinate must brake, regardless of vertical motion")
	_touch(false)
	_drag(anchor + short_drag)
	_check(game.joystick_axis == 0.0, "A released finger must stop dispatching steering updates")

	_touch(true, viewport.size.x * 0.22)
	_drag(viewport.size.x * 0.22 - short_drag)
	_rotate_for(game, 24)
	_check(is_equal_approx(game.turn_velocity, -slow), "A new contact should re-center the joystick and support equal left precision")
	_touch(false)
	_touch(true, viewport.size.x * 0.95)
	_drag(viewport.end.x - 1.0)
	_check(game.joystick_axis > 0.93, "A thumb near the edge must still have access to full steering speed")
	_touch(false)


func _rotate_for(game: Node, frames: int) -> void:
	for frame in frames:
		game._step_rotation(game.STEP)


func _hold_turn(direction: int) -> void:
	var viewport := root.get_visible_rect()
	var anchor := viewport.get_center().x
	_touch(true, anchor)
	_drag(anchor + viewport.size.y * 0.20 * direction)


func _touch(pressed: bool, x: float = -1.0, index: int = 1) -> void:
	var viewport := root.get_visible_rect()
	var event := InputEventScreenTouch.new()
	event.index = index
	event.position = Vector2(x if x >= 0.0 else viewport.get_center().x, viewport.get_center().y)
	event.pressed = pressed
	root.push_input(event, true)


func _drag(x: float, index: int = 1, height: float = 0.5) -> void:
	var event := InputEventScreenDrag.new()
	event.index = index
	event.position = Vector2(x, root.get_visible_rect().size.y * height)
	root.push_input(event, true)


func _fly_to(game: Node, finish: float) -> void:
	while game.distance < finish and game.state == game.State.FLIGHT:
		game._step(game.STEP)


func _check_delayed_reactions(game: Node) -> void:
	var direction := 0
	var reaction_at := 0.0
	for frame in range(21000):
		if game.state != game.State.FLIGHT or game.distance >= 12000.0:
			return
		game._step(game.STEP)
		if frame % 8 != 0:
			continue
		game._update_hud()
		var correction := 0.0
		if game.hud._wall_span > 0:
			correction = Rules.safe_rotation(game._stopping_turn(), game.next_obstacle)
		if correction == 0.0:
			if direction != 0:
				_touch(false)
				direction = 0
			reaction_at = 0.0
		elif direction == 0:
			if reaction_at == 0.0:
				reaction_at = game.elapsed + 0.75
			elif game.elapsed >= reaction_at:
				direction = int(signf(correction))
				_hold_turn(direction)
