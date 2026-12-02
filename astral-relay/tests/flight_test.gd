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
	_tap(1)
	for frame in 36:
		game._step_rotation(game.STEP)
	game._draw_world(0.016)
	_check(game.target_turn == 1 and is_equal_approx(game.roll_position, 1.0), "One tap must rotate exactly one sector")
	_check(game.course.basis.is_equal_approx(Basis(Vector3.BACK, -Rules.SECTOR_ANGLE)), "The tunnel should roll in the opposite direction")
	_check(game.ship.position.is_equal_approx(start_ship) and game.ship.basis.is_equal_approx(Basis.IDENTITY)
		and is_zero_approx(game.camera.basis.x.y), "The ship and camera must keep their horizontal orientation")
	_check_wall_mesh(game)

	for step in range(11):
		_tap(1)
	for frame in 200:
		game._step_rotation(game.STEP)
	_check(game.target_turn == Rules.SECTORS and game.course.transform.basis.is_finite(), "All twelve sectors must be reachable")
	game._draw_world(0.016)
	_check(game.course.basis.is_equal_approx(Basis.IDENTITY), "Twelve steps must complete a full revolution")
	_touch(-1, true)
	for frame in 67:
		game._step_rotation(game.STEP)
	_touch(-1, false)
	var held_target: int = game.target_turn
	for frame in 80:
		game._step_rotation(game.STEP)
	_check(held_target <= 9 and game.target_turn == held_target, "Holding must repeat steps and releasing must stop input")

	game._launch()
	_fly_to(game, 110.0)
	game._update_hud()
	_check(game.stored_cells == 1, "The starting sector should contain the first cell")
	_check(game.hud._route_hint == "1 CRAN  À DROITE  →", "The first wall should identify a safe step well in advance")
	_fly_to(game, 273.0)
	_check(game.shield == game.MAX_SHIELD - 1, "Hitting the wall in a blocked sector should cost one shield point")

	game._launch()
	_fly_to(game, 216.0)
	_tap(1)
	_fly_to(game, 273.0)
	_check(game.shield == game.MAX_SHIELD, "One late right tap should still clear the first wall")
	game._pause()
	_tap(-1)
	_check(game.target_turn == 1 and game.state == game.State.PAUSE, "Pause must block new steering input")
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
			_check(hazard.distance - previous >= 288.0 or previous == 0.0, "Walls should allow at least 288 meters between them")
			_check(sample.open < 0.10 and hazard.span >= 3 and hazard.span <= 7 and pickup.type == Rules.NONE,
				"Each wall should fit a closed tunnel with a clear passage and its own row")
			for sector in Rules.SECTORS:
				if hazard.covers(sector):
					covered |= 1 << sector
				var correction := Rules.safe_turn(sector, hazard)
				_check(not hazard.covers(sector + correction, Rules.WALL_MARGIN) and absi(correction) <= 4,
					"Every starting sector must have a nearby safe step")
			previous = hazard.distance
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


func _touch(direction: int, pressed: bool) -> void:
	var event := InputEventScreenTouch.new()
	event.index = 1
	event.position = root.get_visible_rect().size * Vector2(0.8 if direction > 0 else 0.2, 0.5)
	event.pressed = pressed
	root.push_input(event, true)


func _tap(direction: int) -> void:
	_touch(direction, true)
	_touch(direction, false)


func _fly_to(game: Node, finish: float) -> void:
	while game.distance < finish and game.state == game.State.FLIGHT:
		game._step(game.STEP)


func _check_delayed_reactions(game: Node) -> void:
	var planned_turn := 0
	var delay := 0.0
	for frame in range(21000):
		if game.state != game.State.FLIGHT or game.distance >= 12000.0:
			return
		game._step(game.STEP)
		if frame % 8 == 0 and planned_turn == 0:
			game._update_hud()
			if game.hud._wall_span > 0:
				planned_turn = Rules.safe_turn(game.target_turn, game.next_obstacle)
				if planned_turn != 0:
					delay = 0.75
		if planned_turn != 0:
			delay -= game.STEP
			if delay <= 0.0:
				var side := signi(planned_turn)
				_tap(side)
				planned_turn -= side
				delay = 0.16
