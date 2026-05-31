package com.panaderia.concurrencia;

import com.panaderia.concurrencia.modelo.Cliente;
import com.panaderia.concurrencia.modelo.Producto;
import com.panaderia.concurrencia.modelo.VentaPanCasa;
import jakarta.persistence.*;

public class MainPanCasa {

    private static final EntityManagerFactory emf =
            Persistence.createEntityManagerFactory("PanCasaPU");

    public static void main(String[] args) throws InterruptedException {

        System.out.println("=== SISTEMA DE VENTAS - PAN DE CASA ===");

        reiniciarDatos();

        Thread cajero1 = new Thread(() -> venderPanCasa(1L, 1L, 30), "Cajero 1 - Maria");
        Thread cajero2 = new Thread(() -> venderPanCasa(2L, 1L, 25), "Cajero 2 - Carlos");

        cajero1.start();
        cajero2.start();

        cajero1.join();
        cajero2.join();

        mostrarStockFinal();

        emf.close();
    }

    private static void reiniciarDatos() {
        EntityManager em = emf.createEntityManager();

        try {
            em.getTransaction().begin();

            em.createQuery("DELETE FROM VentaPanCasa").executeUpdate();
            em.createQuery("DELETE FROM Producto").executeUpdate();
            em.createQuery("DELETE FROM Cliente").executeUpdate();

            Cliente maria = new Cliente("Maria");
            Cliente carlos = new Cliente("Carlos");
            Producto panCasa = new Producto("Pan de Casa", 50);

            em.persist(maria);
            em.persist(carlos);
            em.persist(panCasa);

            em.getTransaction().commit();

            System.out.println("Datos iniciales cargados correctamente.");
            System.out.println("Stock inicial de Pan de Casa: 50 unidades");

        } catch (Exception e) {
            em.getTransaction().rollback();
            System.out.println("Error al reiniciar datos: " + e.getMessage());
        } finally {
            em.close();
        }
    }

    private static void venderPanCasa(Long clienteId, Long productoId, int cantidad) {
        EntityManager em = emf.createEntityManager();

        try {
            em.getTransaction().begin();

            Producto producto = em.find(
                    Producto.class,
                    productoId,
                    LockModeType.PESSIMISTIC_WRITE
            );

            Cliente cliente = em.find(Cliente.class, clienteId);

            System.out.println(Thread.currentThread().getName()
                    + " intenta vender " + cantidad + " unidades.");

            System.out.println(Thread.currentThread().getName()
                    + " lee stock actual: " + producto.getStock());

            Thread.sleep(1000);

            if (producto.getStock() >= cantidad) {
                producto.setStock(producto.getStock() - cantidad);

                VentaPanCasa venta = new VentaPanCasa(cliente, producto, cantidad);
                em.persist(venta);

                em.getTransaction().commit();

                System.out.println(Thread.currentThread().getName()
                        + " venta realizada correctamente. Cantidad vendida: " + cantidad);

            } else {
                em.getTransaction().rollback();

                System.out.println(Thread.currentThread().getName()
                        + " venta rechazada. Stock insuficiente para vender " + cantidad);
            }

        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }

            System.out.println(Thread.currentThread().getName()
                    + " error: " + e.getMessage());

        } finally {
            em.close();
        }
    }

    private static void mostrarStockFinal() {
        EntityManager em = emf.createEntityManager();

        try {
            Producto producto = em.find(Producto.class, 1L);

            System.out.println("==================================");
            System.out.println("Stock final de " + producto.getNombre()
                    + ": " + producto.getStock() + " unidades");
            System.out.println("==================================");

        } finally {
            em.close();
        }
    }
}