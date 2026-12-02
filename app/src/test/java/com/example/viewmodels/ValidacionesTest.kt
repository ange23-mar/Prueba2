package com.example.viewmodels

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidacionesTest {

    // ---------- cantidadValida ----------

    @Test
    fun `cantidadValida acepta enteros dentro del rango`() {
        assertEquals(1, Validaciones.cantidadValida("1"))
        assertEquals(250, Validaciones.cantidadValida("250"))
        assertEquals(Validaciones.MAX_CANTIDAD, Validaciones.cantidadValida("100000"))
    }

    @Test
    fun `cantidadValida ignora espacios alrededor`() {
        assertEquals(42, Validaciones.cantidadValida("  42 "))
    }

    @Test
    fun `cantidadValida rechaza cero, negativos y valores sobre el maximo`() {
        assertNull(Validaciones.cantidadValida("0"))
        assertNull(Validaciones.cantidadValida("-5"))
        assertNull(Validaciones.cantidadValida("100001"))
    }

    @Test
    fun `cantidadValida rechaza texto, decimales y vacio`() {
        assertNull(Validaciones.cantidadValida(""))
        assertNull(Validaciones.cantidadValida("   "))
        assertNull(Validaciones.cantidadValida("abc"))
        assertNull(Validaciones.cantidadValida("3.5"))
        assertNull(Validaciones.cantidadValida("99999999999")) // desborda Int
    }

    // ---------- esSoloLetras ----------

    @Test
    fun `esSoloLetras acepta nombres con tildes, enie y dieresis`() {
        assertTrue(Validaciones.esSoloLetras("Juan"))
        assertTrue(Validaciones.esSoloLetras("María José"))
        assertTrue(Validaciones.esSoloLetras("Íñigo Muñoz Güemes"))
        assertTrue(Validaciones.esSoloLetras("  Ana  ".trim()))
    }

    @Test
    fun `esSoloLetras recorta espacios exteriores`() {
        assertTrue(Validaciones.esSoloLetras("  Pedro Pérez  "))
    }

    @Test
    fun `esSoloLetras rechaza numeros, simbolos y dobles espacios`() {
        assertFalse(Validaciones.esSoloLetras("Juan2"))
        assertFalse(Validaciones.esSoloLetras("Juan-Pablo"))
        assertFalse(Validaciones.esSoloLetras("Juan  Pablo"))
        assertFalse(Validaciones.esSoloLetras(""))
        assertFalse(Validaciones.esSoloLetras("   "))
    }

    @Test
    fun `esSoloLetras respeta el largo maximo`() {
        assertTrue(Validaciones.esSoloLetras("a".repeat(Validaciones.MAX_NOMBRE)))
        assertFalse(Validaciones.esSoloLetras("a".repeat(Validaciones.MAX_NOMBRE + 1)))
    }

    // ---------- emailValido ----------

    @Test
    fun `emailValido acepta formatos comunes`() {
        assertTrue(Validaciones.emailValido("admin@rinconsur.cl"))
        assertTrue(Validaciones.emailValido("nombre.apellido+tag@mail.empresa.com"))
        assertTrue(Validaciones.emailValido("  cliente@rinconsur.cl  "))
    }

    @Test
    fun `emailValido rechaza formatos invalidos`() {
        assertFalse(Validaciones.emailValido(""))
        assertFalse(Validaciones.emailValido("sin-arroba.cl"))
        assertFalse(Validaciones.emailValido("usuario@"))
        assertFalse(Validaciones.emailValido("usuario@dominio"))
        assertFalse(Validaciones.emailValido("usuario@dominio.c"))
        assertFalse(Validaciones.emailValido("usu ario@dominio.cl"))
    }

    // ---------- passwordValida ----------

    @Test
    fun `passwordValida exige el minimo de caracteres`() {
        assertFalse(Validaciones.passwordValida(""))
        assertFalse(Validaciones.passwordValida("a".repeat(Validaciones.MIN_PASSWORD - 1)))
        assertTrue(Validaciones.passwordValida("a".repeat(Validaciones.MIN_PASSWORD)))
    }
}
