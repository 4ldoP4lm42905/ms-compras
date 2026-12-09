package com.example.ms_compras.exception;

/** 409: la operacion choca con el estado actual de los datos (duplicado, en uso, sin stock). */
public class ConflictoException extends RuntimeException {
    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
