package com.diseno.miApp.Consultor;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "consultor")
public class Consultor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    // Identificador de ingreso: único, en mayúsculas y de 15 caracteres como máximo.
    @Column(nullable = false, length = 15)
    private String usuario;

    // Se persiste el hash BCrypt, igual que la contraseña del candidato.
    @Column(nullable = false, length = 255)
    private String contrasenia;

    protected Consultor() {
    }

    public Consultor(String nombre, String usuario, String contrasenia) {
        this.nombre = nombre;
        this.usuario = usuario;
        this.contrasenia = contrasenia;
    }
    public Consultor (String nombre) {
        this.nombre = nombre;
        
    
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getUsuario() {
        return usuario;
    }

    public String getContrasenia() {
        return contrasenia;
    }
}
