package com.eduardo.freio

import android.app.admin.DeviceAdminReceiver

/** Como administrador do dispositivo, o Freio não pode ser desinstalado num impulso. */
class AdminReceiver : DeviceAdminReceiver()
