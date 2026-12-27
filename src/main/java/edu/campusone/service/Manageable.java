package edu.campusone.service;

import java.util.List;
import java.util.Optional;

/**
 * Common CRUD contract implemented by the manager/service classes. It also
 * lets the GUI work with any record type through one consistent abstraction.
 */
public interface Manageable<T> {

    List<T> findAll();

    Optional<T> findById(int id);

    T save(T entity);

    boolean delete(int id);

    List<T> search(String keyword);
}
