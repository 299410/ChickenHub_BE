package com.chickenhub.catalog.domain;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "units_of_measure")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UnitOfMeasure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, unique = true, length = 30)
    private String code;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    public UnitOfMeasure(String code, String name) {
        this.code = code.trim().toUpperCase();
        this.name = name.trim();
    }
}
