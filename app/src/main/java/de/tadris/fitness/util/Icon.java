/*
 * Copyright (c) 2026 Jannis Scheibe <jannis@tadris.de>
 *
 * This file is part of FitoTrack
 *
 * FitoTrack is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     FitoTrack is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package de.tadris.fitness.util;

import androidx.annotation.DrawableRes;

import de.tadris.fitness.R;

public enum Icon {

    RUNNING("running", R.drawable.act_run),
    WALKING("walking", R.drawable.act_walk),
    CYCLING("cycling", R.drawable.act_bike),
    INLINE_SKATING("inline_skating", R.drawable.act_inline_skating),
    SKATEBOARDING("skateboarding", R.drawable.act_skateboarding),
    ROWING("rowing", R.drawable.act_rowing),
    BIKE_SCOOTER("bike_scooter", R.drawable.act_bike_scooter),
    CAR("car", R.drawable.act_car),
    E_BIKE("e-bike", R.drawable.act_e_bike),
    E_SCOOTER("e-scooter", R.drawable.act_e_scooter),
    FOLLOW_SIGN("follow-sign", R.drawable.act_follow_sign),
    HIKING("hiking", R.drawable.act_hiking),
    MOPED("moped", R.drawable.act_moped),
    POOL("pool", R.drawable.act_pool),
    BALL("ball", R.drawable.act_ball),
    AMERICAN_FOOTBALL("american-football", R.drawable.act_american_football),
    GOLF("golf", R.drawable.act_golf),
    HANDBALL("handball", R.drawable.act_handball),
    MOTOR_SPORTS("motor-sports", R.drawable.act_motorsports),
    MOTOR_CYCLE("motor-cycle", R.drawable.act_motor_cycle),
    RIDING("riding", R.drawable.act_ride),
    ADD("add", R.drawable.ic_add_white),
    DOWNHILL_SKI("downhill_ski", R.drawable.act_downhill_ski),
    CROSS_COUNTRY_SKI("cross_country_ski", R.drawable.act_cross_country_ski),
    ROPE_SKIPPING("rope_skipping", R.drawable.act_rope_skipping),
    PUSH_UPS("push_ups", R.drawable.act_push_ups),
    PULL_UPS("pull_ups", R.drawable.act_pull_ups),
    TRAMPOLINE_JUMPING("trampoline_jumping", R.drawable.act_trampoline_jumping),
    WHEELCHAIR("wheelchair", R.drawable.act_wheelchair),
    WHEELCHAIR_FAST("wheelchair_fast", R.drawable.act_wheelchair_fast),
    OTHER("other", R.drawable.act_other);

    public final String name;

    @DrawableRes
    public final int iconRes;

    Icon(String name, int iconRes) {
        this.name = name;
        this.iconRes = iconRes;
    }

    @DrawableRes
    public static int getIcon(String iconName) {
        for (Icon icon : values()) {
            if (icon.name.equals(iconName)) {
                return icon.iconRes;
            }
        }
        if (iconName.equals("list")) {
            return R.drawable.ic_list;
        }
        return OTHER.iconRes;
    }

}
