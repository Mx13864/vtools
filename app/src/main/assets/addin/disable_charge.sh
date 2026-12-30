#!/system/bin/sh

function set_value()
{
    if [[ -f "$1" ]];
    then
        chmod 0666 "$1"
        echo "$2" > "$1"
    fi
}

function backup_value()
{
    if [[ -f "$1" ]] && [[ -z `getprop $2` ]];
    then
        setprop $2 "`cat $1`"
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

if [[ -f $bce ]] || [[ -f $suspend ]] || [[ -f $suspend2 ]] || [[ -f $ce ]] || [[ -f $mmi ]] || [[ -f $cms ]] || [[ -f $oplus ]]
then
    set_value $bce 0
    set_value $suspend 1
    set_value $suspend2 1
    set_value $ce 0
    set_value $mmi 0
    set_value $cms 1
    set_value $oplus 1
    setprop vtools.bp 1
elif [[ -f $max ]]
then
    current_max_path="/sys/class/power_supply/battery/constant_charge_current_max"
    current_max_backup="vtools.charge.current.max"
    current_max=`getprop $current_max_backup`
    if [[ "$current_max" == "" ]] && [[ -f $current_max_path ]]; then
        setprop $current_max_backup `cat $current_max_path`
    fi

    set_value $max 0
    setprop vtools.bp 1
elif [[ -f $limit ]] || [[ -f $meizu ]] || [[ -f $meizu2 ]]
then
    backup_value $limit "vtools.charge.control.limit"
    backup_value $meizu "vtools.charge.meizu.level"
    backup_value $meizu2 "vtools.charge.meizu.wired.level"
    set_value $limit 0
    set_value $meizu 0
    set_value $meizu2 0
    setprop vtools.bp 1
else
    echo 'error'
fi
