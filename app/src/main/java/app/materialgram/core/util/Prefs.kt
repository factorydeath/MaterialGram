package app.materialgram.core.util

import android.annotation.SuppressLint
import android.content.SharedPreferences

/**
 * Синхронная запись настроек: в отличие от [SharedPreferences.Editor.apply], данные на диске к моменту возврата.
 * Нужна там, где потеря записи при падении процесса ломает состояние — смена аккаунта, блокировки, ключи баз.
 */
@SuppressLint("ApplySharedPref")
fun SharedPreferences.Editor.commitSync(): Boolean = commit()
