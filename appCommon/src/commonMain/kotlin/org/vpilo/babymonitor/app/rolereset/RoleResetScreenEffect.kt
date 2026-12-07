package org.vpilo.babymonitor.app.rolereset

sealed interface RoleResetScreenEffect {
    data object Reset : RoleResetScreenEffect
}
