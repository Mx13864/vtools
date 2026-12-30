MODDIR=${0%/*}

# MODDIR=/data/adb/modules/scene_systemless

# replace_files /my_product
replace_files() {
  folder="$1"
  find "$MODDIR/$folder" -type f 2>/dev/null | while read -r src; do
    dst="${src#$MODDIR}"
    [[ -f "$dst" ]] && mount --bind "$src" "$dst"
  done
}

overlay_mount(){
   parent=$1
   src=$MODDIR/$parent
   any=$(find "$src" -mindepth 1 -type f | head -1)
   [[ "$any" == "" ]] && return 0
   # 分区根下有子挂载时 overlay 会遮住它们，退回 bind
   grep -q " /$parent/" /proc/mounts && return 1
   tmp=/dev/swap_$parent
   rm -rf $tmp 2>/dev/null
   mkdir -p $tmp || return 1
   /system/bin/cp -af --preserve=all "$src/." "$tmp/" || { rm -rf $tmp; return 1; }
   mount -t overlay -o lowerdir="$tmp:$parent" overlay $parent
}

# 需要手动挂载的目录
mount_folders='my_product my_heytap my_stock odm'
if [[ "$KSU" == "true" ]] || [[ "$(which ksud)" != "" ]] || [[ $(which apd) != "" ]]; then
  # busybox sh 的 [[ 不支持 > 字符串比较（会被当重定向，cwd 只读时条件恒假），改用 POSIX 写法
  ksud_major=$(ksud --version 2>/dev/null | cut -d' ' -f2 | cut -d. -f1)
  if [ "$ksud_major" -ge 3 ] 2>/dev/null; then
    mount_folders="$(ls $MODDIR | tr '\n' ' ')"
    meta=/data/adb/metamodule
    if [[ -d $meta ]] && [[ ! -f $meta/disable ]]; then
      meta_module=$(grep 'id=' $meta/module.prop | cut -f2 -d'=')
      case "$meta_module"
      in
        "magic_mount"*)
          skip_mount="system product vendor odm system_ext"
          # mmrs 配置过的分区也会接管，一并排除
          mmrs_cfg=/data/adb/magic_mount/config.toml
          if [[ -f $mmrs_cfg ]]; then
            skip_mount="$skip_mount $(sed -n 's/^partitions = \[\(.*\)\]/\1/p' $mmrs_cfg | grep -o '"[^"]*"' | tr -d '"')"
            skip_mount="$skip_mount $(sed -n 's/^extra_mount = \[\(.*\)\]/\1/p' $mmrs_cfg | grep -o '"[^"]*"' | tr -d '"')"
          fi
          ;;
        "hybrid_mount"*)
          # 如果不在黑名单，那就直接退出，hybrid-mount 会处理
          [[ "$(grep extreme_gt /data/adb/hybrid-mount/module_blacklist.toml)" == '' ]] && exit 0
          ;;
        "nomount"*)
          exit 0 # 它已经全包了，不用我们自己挂
          ;;
        *)
          skip_mount="system product vendor odm system_ext"
          ;;
      esac
    fi
  else
    skip_mount="odm"
  fi
fi

# 排除掉元模块已经接管的分区
if [[ "$skip_mount" != '' ]]; then
  for dir in $skip_mount; do
    mount_folders=$(echo " $mount_folders " | sed "s/ $dir / /")
  done
  mount_folders=$(echo $mount_folders)
fi

for parent in $mount_folders; do
  if [ -d "$MODDIR/$parent" ] && [ -d "/$parent" ]; then
    overlay_mount $parent || replace_files $parent
  fi
done
