// Convert angles from straight down to the tangent-plane coordinates of the void sky.
const float DISK_PROJECTION_SCALE = 1.28;
const float HORIZON_RADIUS = DISK_PROJECTION_SCALE * tan(radians(15.0));
const float RIM_OUTER_RADIUS = DISK_PROJECTION_SCALE * tan(radians(16.2));
const float RIM_WIDTH = RIM_OUTER_RADIUS - HORIZON_RADIUS;
const float PENROSE_HORIZON_SCALE = 0.68;
