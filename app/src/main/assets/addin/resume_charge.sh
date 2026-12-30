#!/system/bin/sh

function set_value()
{
    if [[ -f "$1" ]];
    then
        chmod 0666 "$1"
        echo "$2" > "$1"
    fi
}

function restore_value()
{
    local backup=`getprop $2`
    if [[ ! "$backup" == "" ]] && [[ -f "$1" ]];
    then
        set_value $1 $backup
        setprop $2 ""
    fi
}

max='/sys/class/power_supply/battery/constant_charge_current_max'
bce='/sys/class/power_supply/battery/battery_charging_enabled'
suspend='/sys/class/power_supply/battery/input_suspend'
suspend2='/sys/class/qcom-battery/input_suspend'
ce='/sys/class/power_supply/battery/charging_enabled'
mmi='/sys/class/power_supply/battery/mmi_charging_enable'
cms='/sys/class/cms_class/disable_charge'
oplus='/proc/oplus-votable/CHG_DISABLE/force_active'
limit='/sys/class/power_supply/battery/charge_control_limit'
meizu='/sys/class/meizu/charger/wired_level'
meizu2='/sys/class/meizu/charger/wired/wired_level'

if [[ -f $max ]] && [[ `cat $max` = "0" ]]
then
    set_value $max 3000000
    current_max_path=$max
    # "/sys/class/power_supply/battery/constant_charge_current_max"
    current_max_backup="vtools.charge.current.max"
    current_max=`getprop $current_max_backup`
    if [[ ! "$current_max" == "" ]] ; then
        set_value $current_max_path $current_max
    fi
fi;

restore_value $limit "vtools.charge.control.limit"
restore_value $meizu "vtools.charge.meizu.level"
restore_value $meizu2 "vtools.charge.meizu.wired.level"

if [[ -f $bce ]] || [[ -f $suspend ]] || [[ -f $suspend2 ]] || [[ -f $ce ]] || [[ -f $mmi ]] || [[ -f $cms ]] || [[ -f $oplus ]] || [[ -f $limit ]] || [[ -f $meizu ]] || [[ -f $meizu2 ]]
then
    set_value $bce 1
    set_value $suspend 0
    set_value $suspend2 0
    set_value $ce 1
    set_value $mmi 1
    set_value $cms 0
    set_value $oplus 0
    setprop vtools.bp 0
else
    echo 'error'
fi;
