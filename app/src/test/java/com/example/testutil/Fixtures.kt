package com.example.testutil

import com.example.repository.models.Acceso
import com.example.repository.models.RangoEtario
import com.example.repository.models.RolUsuario
import com.example.repository.models.TipoFlujo
import com.example.repository.models.Usuario

/** Datos de prueba reutilizables. */
object Fixtures {

    val acceso1 = Acceso(id = 1, nombreAcceso = "Acceso 1", ubicacionDescripcion = "Mall - entrada principal")
    val acceso2 = Acceso(id = 2, nombreAcceso = "Acceso 2", ubicacionDescripcion = "Mall - entrada lateral")

    val admin = Usuario(
        id = 1,
        nombre = "Administrador",
        email = "admin@rinconsur.cl",
        password = "admin123",
        rol = RolUsuario.ADMINISTRADOR
    )

    val cliente = Usuario(
        id = 2,
        nombre = "Cliente Demo",
        email = "cliente@rinconsur.cl",
        password = "cliente123",
        rol = RolUsuario.CLIENTE,
        tipoCliente = TipoFlujo.COMPRA,
        rangoEtario = RangoEtario.ADULTO_30_44
    )
}
