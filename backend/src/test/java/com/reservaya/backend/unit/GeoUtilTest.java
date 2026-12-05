package com.reservaya.backend.unit;

import com.reservaya.backend.util.GeoUtil;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Pruebas unitarias de la fórmula de Haversine usada en /negocios/cercanos. */
class GeoUtilTest {

    @Test
    void laDistanciaDeUnPuntoConsigoMismoEsCero() {
        assertThat(GeoUtil.distanciaKm(16.7531, -93.1156, 16.7531, -93.1156)).isZero();
    }

    @Test
    void calculaUnaDistanciaConocida() {
        // Tuxtla Gutiérrez -> San Cristóbal de las Casas: ~51 km en línea recta.
        double km = GeoUtil.distanciaKm(16.7531, -93.1156, 16.7370, -92.6376);
        assertThat(km).isCloseTo(51.0, within(3.0));
    }

    @Test
    void esSimetrica() {
        double ida = GeoUtil.distanciaKm(16.75, -93.11, 19.43, -99.13);
        double vuelta = GeoUtil.distanciaKm(19.43, -99.13, 16.75, -93.11);
        assertThat(ida).isCloseTo(vuelta, within(1e-9));
    }
}
