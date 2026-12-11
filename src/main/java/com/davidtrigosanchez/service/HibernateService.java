package com.davidtrigosanchez.service;

import com.davidtrigosanchez.model.Mascota;
import com.davidtrigosanchez.model.Visita;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;

import java.math.BigDecimal;
import java.util.List;

public class HibernateService {

    private final SessionFactory sessionFactory;

    public HibernateService() {
        this.sessionFactory = new Configuration().configure().buildSessionFactory();
    }

    public void cerrar() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
        }
    }

    // H6: Guardar mascota nueva junto con sus visitas en una sola operación
    public void guardarMascotaConVisitas(Mascota mascota) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();
            session.persist(mascota);
            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // H7: Ver ficha completa de una mascota con todas sus visitas
    public Mascota buscarFichaCompleta(int mascotaId) {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery(
                            "SELECT m FROM Mascota m LEFT JOIN FETCH m.visitas WHERE m.id = :id",
                            Mascota.class)
                    .setParameter("id", mascotaId)
                    .uniqueResult();
        }
    }

    // H8: Mover una visita de una mascota a otra
    public void moverVisita(int visitaId, int mascotaDestinoId) {
        Transaction tx = null;
        try (Session session = sessionFactory.openSession()) {
            tx = session.beginTransaction();

            Visita visita = session.get(Visita.class, visitaId);
            Mascota destino = session.get(Mascota.class, mascotaDestinoId);

            if (visita == null || destino == null) {
                throw new IllegalArgumentException("Visita o mascota destino no encontrada.");
            }

            Mascota origen = visita.getMascota();
            if (origen != null) {
                origen.removeVisita(visita);
            }
            destino.addVisita(visita);

            tx.commit();
        } catch (Exception e) {
            if (tx != null) tx.rollback();
            throw e;
        }
    }

    // H9: Listar visitas cuyo importe supere un parámetro, ordenadas de mayor a menor
    public List<Visita> visitasCaras(BigDecimal importeMinimo) {
        try (Session session = sessionFactory.openSession()) {
            return session.createQuery(
                            "SELECT v FROM Visita v JOIN FETCH v.mascota m WHERE v.importe > :min ORDER BY v.importe DESC",
                            Visita.class)
                    .setParameter("min", importeMinimo)
                    .list();
        }
    }
}