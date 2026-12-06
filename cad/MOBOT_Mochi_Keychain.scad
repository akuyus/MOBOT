// MOBOT Mochi Gate Controller — provisional two-part enclosure
// Units are millimetres. Fit-check electronics before printing.
$fn = 64;
part = "front"; // Select "front" or "rear" in OpenSCAD.

module rounded_box(x, y, z, r) {
    minkowski() {
        cube([x - 2*r, y - 2*r, z - 2*r], center = true);
        sphere(r = r);
    }
}

module outer_shell_shape() {
    union() {
        translate([0, 0, 39]) rounded_box(62, 34, 55, 11);
        translate([-36, 0, 39]) rotate([0, 90, 0]) cylinder(h = 7, d = 25, center = true);
        translate([ 36, 0, 39]) rotate([0, 90, 0]) cylinder(h = 7, d = 25, center = true);
        translate([0, 0, 9]) rounded_box(60, 32, 12, 4);
        difference() {
            translate([0, 0, 70]) rounded_box(17, 7, 12, 3);
            translate([0, 0, 70]) cube([9, 12, 6], center = true);
        }
    }
}

module front_shell() {
    difference() {
        union() {
            outer_shell_shape();
            for (x = [-24, 24], z = [20, 58]) {
                translate([x, -10, z]) rotate([90, 0, 0]) cylinder(h = 8, d = 5.4, center = true);
            }
            translate([0, -5, 20]) cube([47, 2.0, 2.0], center = true);
            translate([0, -5, 57]) cube([47, 2.0, 2.0], center = true);
        }
        translate([0, -2, 39]) cube([55, 31, 45], center = true);
        hull() {
            for (x = [-17, 17], z = [33, 51]) {
                translate([x, 16.8, z]) rotate([90, 0, 0]) cylinder(h = 1.2, d = 6, center = true);
            }
        }
        translate([29.8, 0, 39]) rotate([0, 90, 0]) cylinder(h = 2.4, d = 14, center = true);
        for (x = [-24, 24], z = [20, 58]) {
            translate([x, -10, z]) rotate([90, 0, 0]) cylinder(h = 14, d = 2.2, center = true);
        }
        translate([0, -18, 16]) cube([10, 8, 4.8], center = true);
        translate([24, -7, 39]) cube([8, 14, 3], center = true);
    }
}

module rear_cover() {
    difference() {
        hull() {
            for (x = [-26, 26], z = [16, 62]) {
                translate([x, -18.3, z]) rotate([90, 0, 0]) cylinder(h = 2.4, d = 6, center = true);
            }
        }
        translate([0, -18.3, 16]) cube([10, 8, 4.8], center = true);
        for (x = [-24, 24], z = [20, 58]) {
            translate([x, -18.3, z]) rotate([90, 0, 0]) cylinder(h = 8, d = 2.8, center = true);
        }
    }
}

if (part == "front") front_shell();
if (part == "rear") rear_cover();
