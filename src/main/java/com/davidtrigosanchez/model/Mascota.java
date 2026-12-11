package com.davidtrigosanchez.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "mascota")
public class Mascota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 50)
    private String nombre;

    @Column(nullable = false, length = 30)
    private String especie;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Column(name = "nombre_dueno", nullable = false, length = 80)
    private String nombreDueno;

    @Column(name = "telefono_dueno", length = 20)
    private String telefonoDueno;

    @Column(name = "ultima_visita")
    private LocalDate ultimaVisita;

    @OneToMany(mappedBy = "mascota", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Visita> visitas = new ArrayList<>();

    public Mascota() {}

    public Mascota(String nombre, String especie, LocalDate fechaNacimiento, String nombreDueno, String telefonoDueno) {
        this.nombre = nombre;
        this.especie = especie;
        this.fechaNacimiento = fechaNacimiento;
        this.nombreDueno = nombreDueno;
        this.telefonoDueno = telefonoDueno;
    }

    public void addVisita(Visita visita) {
        visitas.add(visita);
        visita.setMascota(this);
        if (this.ultimaVisita == null || (visita.getFecha() != null && visita.getFecha().isAfter(this.ultimaVisita))) {
            this.ultimaVisita = visita.getFecha();
        }
    }

    public void removeVisita(Visita visita) {
        visitas.remove(visita);
        visita.setMascota(null);
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getEspecie() { return especie; }
    public void setEspecie(String especie) { this.especie = especie; }

    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }

    public String getNombreDueno() { return nombreDueno; }
    public void setNombreDueno(String nombreDueno) { this.nombreDueno = nombreDueno; }

    public String getTelefonoDueno() { return telefonoDueno; }
    public void setTelefonoDueno(String telefonoDueno) { this.telefonoDueno = telefonoDueno; }

    public LocalDate getUltimaVisita() { return ultimaVisita; }
    public void setUltimaVisita(LocalDate ultimaVisita) { this.ultimaVisita = ultimaVisita; }

    public List<Visita> getVisitas() { return visitas; }
    public void setVisitas(List<Visita> visitas) { this.visitas = visitas; }

    @Override
    public String toString() {
        return "Mascota{id=" + id + ", nombre='" + nombre + "', especie='" + especie +
                "', dueno='" + nombreDueno + "', ultimaVisita=" + ultimaVisita + "}";
    }
}