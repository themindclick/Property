package com.propsell.domain.port;

import com.propsell.domain.model.Property;
import java.util.List;
import java.util.Optional;

/** PORT: how the app stores properties. Implement this interface to use any database. */
public interface PropertyRepository {
    List<Property> findAll();

    Optional<Property> findById(String id);

    Property save(Property property);

    void deleteById(String id);

    /** Next listing id such as PS-1045. */
    String nextId();
}
