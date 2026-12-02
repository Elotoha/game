class_name FlightPath
extends RefCounted

const SECTION_LENGTH := 560.0
const ROW_DISTANCE := 24.0
const SECTORS := 12
const SECTOR_ANGLE := TAU / SECTORS
const FLIGHT_RADIUS := 0.67
const FIRST_WALL_ROW := 11
const WALL_BAND_STARTS := [FIRST_WALL_ROW, 71, 127, 179, 227, 271]
const WALL_INTERVALS := [15, 14, 13, 12, 11, 11]
const WALL_MIN_SPANS := [2, 3, 3, 4, 5, 6]
const WALL_MAX_SPANS := [3, 4, 5, 6, 6, 7]
const WALL_HALF_DEPTH := 1.6
const WALL_MARGIN := 0.21
const GUIDE_MARGIN := 0.24
const FORK_START := 270.0
const FORK_END := 456.0

const NONE := 0
const WALL := 1
const ENERGY := 2
const BOOST := 3


class Sample extends RefCounted:
	var x := 0.0
	var y := 0.0
	var radius_x := 0.0
	var radius_y := 0.0
	var open := 0.0
	var split := 0.0
	var branch_offset := 0.0
	var region := 0


class Entity extends RefCounted:
	var type := NONE
	var distance := 0.0
	var sector := 0
	var span := 0
	var branch := 0


	func covers(turn: float, margin: float = 0.0) -> bool:
		return absf(angle_from_center(turn)) <= span * 0.5 + margin

	func angle_from_center(turn: float) -> float:
		var center := sector + (span - 1) * 0.5
		return wrapf(turn - center, -SECTORS * 0.5, SECTORS * 0.5)


var _salt: int
var _phase_x: float
var _phase_y: float
var _branches_enabled: bool
var _placement_sample := Sample.new()


func _init(seed_value: int = 0x41535452, branches_enabled: bool = true) -> void:
	_salt = seed_value & 0x7FFFFFFF
	_phase_x = float(_salt & 0xFFFF) * TAU / 65536.0
	_phase_y = float((_salt >> 15) & 0xFFFF) * TAU / 65536.0
	_branches_enabled = branches_enabled


func section(distance: float) -> int:
	return floori(distance / SECTION_LENGTH)


func split_start(distance: float) -> float:
	return float(section(distance)) * SECTION_LENGTH + FORK_START


func split_end(distance: float) -> float:
	return float(section(distance)) * SECTION_LENGTH + FORK_END


func is_split(distance: float) -> bool:
	var offset := fposmod(distance, SECTION_LENGTH)
	return _branches_enabled and offset >= FORK_START and offset < FORK_END


func has_separate_entities(distance: float) -> bool:
	var offset := fposmod(distance, SECTION_LENGTH)
	return _branches_enabled and offset >= FORK_START + 41.0 and offset < FORK_END - 34.0


func split_choice(distance: float, lateral_x: float, preferred_side: int = 1) -> int:
	var dead_zone := 0.34 if is_split(distance) else 0.55
	if absf(lateral_x) > dead_zone:
		return -1 if lateral_x < 0.0 else 1
	return -1 if preferred_side < 0 else 1


func sample(distance: float, branch: int, out: Sample) -> void:
	var section_index := section(distance)
	var offset := distance - float(section_index) * SECTION_LENGTH
	var region := section_index & 3
	var spread := 0.0
	var branch_side := 0.0
	var width := 19.6 + 1.7 * sin(float(section_index) * 1.83 + _phase_y)
	var opening: float
	match region:
		0: opening = _window(offset, 116.0, 234.0, 22.0)
		1: opening = _window(offset, 78.0, 202.0, 20.0)
		2: opening = _window(offset, 130.0, 245.0, 24.0)
		_: opening = _window(offset, 96.0, 225.0, 26.0)
	if _branches_enabled:
		spread = _ramp(offset - FORK_START, 52.0) * _ramp(FORK_END - offset, 49.0)
		branch_side = float(signi(branch))
		var entrance := _window(offset, FORK_START - 17.0, FORK_START + 43.0, 17.0)
		var exit := _window(offset, FORK_END - 35.0, FORK_END + 17.0, 16.0)
		opening = maxf(opening, 0.87 * maxf(entrance, exit))
		if branch < 0 and region != 1:
			opening = maxf(opening, _window(offset, FORK_START + 49.0, FORK_END - 24.0, 20.0))

	out.x = (
		6.4 * sin(distance * 0.0107 + _phase_x) + 5.6 * sin(distance * 0.0047 + _phase_y)
		+ width * spread * branch_side
	)
	out.y = (
		2.2 * sin(distance * 0.016 + _phase_y) + 2.7 * sin(distance * 0.0061 + _phase_x)
		+ (1.6 + 0.8 * sin(offset * 0.031)) * spread * branch_side
	)
	out.radius_x = 8.7 + 0.43 * sin(distance * 0.027 + _phase_x) + 0.65 * opening
	out.radius_x -= 0.82 * spread * branch_side
	out.radius_y = 5.45 + 0.33 * sin(distance * 0.019 + _phase_y) + 0.47 * opening
	out.radius_y -= 0.28 * spread * branch_side
	out.open = opening
	out.split = spread
	out.branch_offset = width * spread
	out.region = region


func obstacle(row: int, branch: int, out: Entity) -> void:
	_reset_entity(row, branch, out)
	var band := _wall_band(row)
	if band < 0 or _blocks_entities(out.distance, out.branch):
		return
	sample(out.distance, out.branch, _placement_sample)
	if _placement_sample.open > 0.08:
		return
	var key := _row_key(row, out.branch)
	out.type = WALL
	out.sector = key % SECTORS
	var minimum: int = WALL_MIN_SPANS[band]
	var maximum: int = WALL_MAX_SPANS[band]
	out.span = minimum + (key >> 12) % (maximum - minimum + 1)
	match row:
		FIRST_WALL_ROW:
			out.sector = SECTORS - 1
			out.span = 2
		26:
			out.sector = 0
			out.span = 3


func pickup(row: int, branch: int, out: Entity) -> void:
	_reset_entity(row, branch, out)
	if row < 3 or row % 3 != 0 or _wall_band(row) >= 0 or _blocks_entities(out.distance, out.branch):
		return
	var key := _row_key(row, out.branch)
	out.type = BOOST if (key >> 16) % 7 == 0 else ENERGY
	out.sector = key % SECTORS
	match row:
		3:
			out.type = ENERGY
			out.sector = 0
		6:
			out.type = ENERGY
			out.sector = 1
		9:
			out.type = ENERGY
			out.sector = 0
		15:
			out.type = BOOST
			out.sector = 1


static func sector_vector(turn: float) -> Vector2:
	var angle := turn * SECTOR_ANGLE
	return Vector2(sin(angle), -cos(angle))


static func safe_rotation(turn: float, wall: Entity) -> float:
	var clearance := wall.span * 0.5 + WALL_MARGIN + GUIDE_MARGIN
	var offset := wall.angle_from_center(turn)
	if absf(offset) >= clearance:
		return 0.0
	return (-clearance if offset < 0.0 else clearance) - offset


func _wall_band(row: int) -> int:
	for band in range(WALL_BAND_STARTS.size() - 1, -1, -1):
		var first: int = WALL_BAND_STARTS[band]
		if row >= first:
			return band if (row - first) % WALL_INTERVALS[band] == 0 else -1
	return -1


func _blocks_entities(distance: float, branch: int) -> bool:
	var offset := fposmod(distance, SECTION_LENGTH)
	return _branches_enabled and branch == 0 and offset >= FORK_START - 20.0 and offset < FORK_END + 11.0


func _reset_entity(row: int, branch: int, out: Entity) -> void:
	out.distance = float(row) * ROW_DISTANCE
	out.branch = signi(branch) if has_separate_entities(out.distance) else 0
	out.type = NONE
	out.sector = 0
	out.span = 0


func _row_key(row: int, branch: int) -> int:
	var key := (row * 97409 + (branch + 1) * 1201247 + _salt) & 0x7FFFFFFF
	key = ((key ^ (key >> 16)) * 0x45D9F3B) & 0x7FFFFFFF
	key = ((key ^ (key >> 16)) * 0x45D9F3B) & 0x7FFFFFFF
	return key ^ (key >> 16)


func _ramp(distance: float, span: float) -> float:
	var t := clampf(distance / span, 0.0, 1.0)
	return t * t * (3.0 - 2.0 * t)


func _window(distance: float, start: float, end: float, fade: float) -> float:
	return _ramp(distance - start, fade) * _ramp(end - distance, fade)
