package ru.pogodaklimat.parser.model;

public record StationOption(String id, String name, String sourceUrl) {
    @Override
    public String toString() {
        return name;
    }
}
