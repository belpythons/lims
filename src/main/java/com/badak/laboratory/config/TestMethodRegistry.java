/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.config;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import java.util.Arrays;
import java.util.Collections;

@Component
public class TestMethodRegistry {
    private static final Map<String, List<TestMethod>> METHODS_BY_MODULE = new HashMap<String, List<TestMethod>>();

    private static TestMethod m(String code, String name, String body, String ref, String unit) {
        return new TestMethod(code, name, body, ref, unit);
    }

    private static void put(String slug, List<TestMethod> methods) {
        METHODS_BY_MODULE.put(slug, methods);
    }

    public List<TestMethod> forModule(String slug) {
        return METHODS_BY_MODULE.getOrDefault(slug, Collections.emptyList());
    }

    public TestMethod findByCode(String slug, String code) {
        if (code == null) {
            return null;
        }
        return this.forModule(slug).stream().filter(m -> m.code().equals(code)).findFirst().orElse(null);
    }

    static {
        List<TestMethod> water = Arrays.asList(TestMethodRegistry.m("ASTM D1293", "pH of Water", "ASTM", "ASTM D1293-18", "pH"), TestMethodRegistry.m("ASTM D1125", "Electrical Conductivity of Water", "ASTM", "ASTM D1125-14", "\u00b5S/cm"), TestMethodRegistry.m("ASTM D1126", "Hardness in Water", "ASTM", "ASTM D1126-17", "mg/L CaCO3"), TestMethodRegistry.m("ASTM D516", "Sulfate Ion in Water", "ASTM", "ASTM D516-16", "mg/L"), TestMethodRegistry.m("ASTM D512", "Chloride Ion in Water", "ASTM", "ASTM D512-12", "mg/L"), TestMethodRegistry.m("ASTM D1067", "Acidity/Alkalinity of Water", "ASTM", "ASTM D1067-16", "mg/L CaCO3"), TestMethodRegistry.m("ASTM D1252", "Chemical Oxygen Demand (COD)", "ASTM", "ASTM D1252-06", "mg/L O2"), TestMethodRegistry.m("ASTM D5907", "Filterable & Nonfilterable Matter in Water", "ASTM", "ASTM D5907-18", "mg/L"), TestMethodRegistry.m("SNI 06-6989.11", "Cara uji pH dengan pH meter", "SNI", "SNI 06-6989.11-2004", "pH"), TestMethodRegistry.m("SNI 06-6989.14", "Cara uji oksigen terlarut", "SNI", "SNI 06-6989.14-2004", "mg/L"));
        TestMethodRegistry.put("water-routine-extra", water);
        TestMethodRegistry.put("water-non-routine-extra", water);
        TestMethodRegistry.put("water-commwaste", Arrays.asList(TestMethodRegistry.m("SNI 6989.2-2019", "Cara uji COD dengan refluks tertutup", "SNI", "SNI 6989.2:2019", "mg/L"), TestMethodRegistry.m("SNI 6989.72-2009", "Cara uji BOD", "SNI", "SNI 6989.72:2009", "mg/L"), TestMethodRegistry.m("APHA 5210B", "5-Day BOD Test", "APHA", "APHA 5210B-2017", "mg/L"), TestMethodRegistry.m("ASTM D1252", "Chemical Oxygen Demand", "ASTM", "ASTM D1252-06", "mg/L")));
        TestMethodRegistry.put("water-boiler-graph", water);
        List<TestMethod> gas = Arrays.asList(TestMethodRegistry.m("ASTM D1945", "Composition of Natural Gas by GC", "ASTM", "ASTM D1945-14(2019)", "mol%"), TestMethodRegistry.m("ASTM D3588", "Calculation of HHV, Density of Gaseous Fuels", "ASTM", "ASTM D3588-98(2017)", "BTU/SCF"), TestMethodRegistry.m("ISO 6976", "Calculation of GCV, NCV, Density (gases)", "ISO", "ISO 6976:2016", "MJ/m\u00b3"), TestMethodRegistry.m("ISO 6974", "Natural Gas \u2014 Composition", "ISO", "ISO 6974-1:2012", "mol%"), TestMethodRegistry.m("ASTM D1142", "Water Vapor Content of Gaseous Fuels", "ASTM", "ASTM D1142-95(2017)", "lb/MMSCF"), TestMethodRegistry.m("ASTM D5454", "Water Vapor by Electronic Moisture Analyzer", "ASTM", "ASTM D5454-19", "lb/MMSCF"), TestMethodRegistry.m("ASTM D5504", "Sulfur Compounds in Natural Gas by GC-SCD", "ASTM", "ASTM D5504-20", "ppmv"), TestMethodRegistry.m("ASTM D7165", "Mercury in Natural Gas", "ASTM", "ASTM D7165-13(2018)", "\u00b5g/Nm\u00b3"));
        TestMethodRegistry.put("gas-routine", gas);
        TestMethodRegistry.put("gas-extra", gas);
        TestMethodRegistry.put("gas-fuel-gas", gas);
        TestMethodRegistry.put("gas-lng-lrsu", gas);
        TestMethodRegistry.put("gas-lng-tanks", gas);
        TestMethodRegistry.put("gas-lpg-tanks", Arrays.asList(TestMethodRegistry.m("ASTM D2163", "Hydrocarbons in LPG and Propylene by GC", "ASTM", "ASTM D2163-14(2019)", "mol%"), TestMethodRegistry.m("ASTM D1267", "Vapor Pressure of LPG", "ASTM", "ASTM D1267-12(2017)", "psig"), TestMethodRegistry.m("ASTM D2598", "Calculation of Physical Properties (LPG)", "ASTM", "ASTM D2598-12(2017)", "-"), TestMethodRegistry.m("ASTM D1838", "Copper Strip Corrosion (LPG)", "ASTM", "ASTM D1838-17", "rating")));
        TestMethodRegistry.put("gas-lpg-mcr", Arrays.asList(TestMethodRegistry.m("ASTM D2163", "Hydrocarbons in LPG by GC", "ASTM", "ASTM D2163-14", "mol%")));
        TestMethodRegistry.put("gas-btex", Arrays.asList(TestMethodRegistry.m("ASTM D5580", "BTEX in Gasoline by GC", "ASTM", "ASTM D5580-15(2020)", "mass%"), TestMethodRegistry.m("ASTM D6730", "Hydrocarbons by High-Res GC (DHA)", "ASTM", "ASTM D6730-19", "mass%"), TestMethodRegistry.m("EPA TO-15", "VOCs in Air by GC-MS", "EPA", "EPA TO-15:1999", "ppbv")));
        TestMethodRegistry.put("gas-sample-points", Arrays.asList(TestMethodRegistry.m("ISO 8943", "LNG Sampling Procedure", "ISO", "ISO 8943:2007", "-"), TestMethodRegistry.m("GIIGNL", "LNG Custody Transfer Handbook 6.0", "GIIGNL", "GIIGNL CT 6.0:2020", "-")));
        TestMethodRegistry.put("gas-routine-schedule", Arrays.asList(TestMethodRegistry.m("Internal", "Lab Routine Sampling Schedule", "Internal", "Badak LNG SOP", "-")));
        TestMethodRegistry.put("shipment-lng-loading", Arrays.asList(TestMethodRegistry.m("ISO 8943", "LNG Sampling", "ISO", "ISO 8943:2007", "-"), TestMethodRegistry.m("ISO 6578", "Calculation of Density of LNG", "ISO", "ISO 6578:2017", "kg/m\u00b3"), TestMethodRegistry.m("ISO 6976", "Calculation of GCV (LNG)", "ISO", "ISO 6976:2016", "MJ/m\u00b3"), TestMethodRegistry.m("GIIGNL", "LNG Custody Transfer Handbook 6.0", "GIIGNL", "GIIGNL CT 6.0:2020", "-")));
        TestMethodRegistry.put("shipment-report", Arrays.asList(TestMethodRegistry.m("Internal", "Shipment Quality Report", "Internal", "Badak LNG SOP", "-")));
        List<TestMethod> amine = Arrays.asList(TestMethodRegistry.m("ASTM D6285", "Amine Concentration in MDEA", "ASTM", "ASTM D6285-12(2018)", "wt%"), TestMethodRegistry.m("ASTM D6064", "Heat-Stable Salts in MDEA Solution", "ASTM", "ASTM D6064-11(2018)", "ppm"), TestMethodRegistry.m("UOP 962", "H2S/CO2 Loading in Lean/Rich Amine", "UOP", "UOP 962-08", "mol/mol"), TestMethodRegistry.m("ASTM D7657", "Particulates in Amine Solutions", "ASTM", "ASTM D7657-12(2017)", "mg/L"));
        TestMethodRegistry.put("amine-routine", amine);
        TestMethodRegistry.put("amine-non-routine", amine);
        List<TestMethod> lube = Arrays.asList(TestMethodRegistry.m("ASTM D445", "Kinematic Viscosity", "ASTM", "ASTM D445-21", "cSt"), TestMethodRegistry.m("ASTM D6304", "Water by Karl Fischer Coulometry", "ASTM", "ASTM D6304-20", "ppm"), TestMethodRegistry.m("ISO 4406", "Particle Contamination (cleanliness code)", "ISO", "ISO 4406:2017", "code"), TestMethodRegistry.m("ASTM D974", "Acid/Base Number by Color-Indicator Titration", "ASTM", "ASTM D974-21", "mg KOH/g"), TestMethodRegistry.m("ASTM D664", "Acid Number by Potentiometric Titration", "ASTM", "ASTM D664-18", "mg KOH/g"), TestMethodRegistry.m("ASTM D5185", "Wear Metals (ICP) in Used Oil", "ASTM", "ASTM D5185-18", "ppm"));
        TestMethodRegistry.put("lube-routine", lube);
        TestMethodRegistry.put("lube-routine-extra", lube);
        TestMethodRegistry.put("lube-non-routine-extra", lube);
        TestMethodRegistry.put("lube-sample-location", Arrays.asList(TestMethodRegistry.m("Internal", "Lube Sample Master List", "Internal", "Badak LNG SOP", "-")));
        TestMethodRegistry.put("condensate-quality", Arrays.asList(TestMethodRegistry.m("ASTM D86", "Distillation at Atmospheric Pressure", "ASTM", "ASTM D86-20", "\u00b0C"), TestMethodRegistry.m("ASTM D4052", "Density by Digital Density Meter", "ASTM", "ASTM D4052-22", "kg/m\u00b3"), TestMethodRegistry.m("ASTM D5191", "Vapor Pressure of Petroleum (Mini RVP)", "ASTM", "ASTM D5191-21", "psi"), TestMethodRegistry.m("ASTM D3230", "Salt Content (Electrometric)", "ASTM", "ASTM D3230-19", "lb/1000bbl"), TestMethodRegistry.m("ASTM D4928", "Water in Crude (Coulometric KF)", "ASTM", "ASTM D4928-12(2018)", "ppm"), TestMethodRegistry.m("ASTM D4294", "Sulfur by EDXRF", "ASTM", "ASTM D4294-21", "wt%"), TestMethodRegistry.m("ASTM D287", "API Gravity (Hydrometer)", "ASTM", "ASTM D287-12b(2019)", "\u00b0API")));
        List<TestMethod> emission = Arrays.asList(TestMethodRegistry.m("EPA Method 6", "Sulfur Dioxide (SO2) from Stationary Sources", "EPA", "40 CFR Part 60, Method 6", "ppmv"), TestMethodRegistry.m("EPA Method 7", "Nitrogen Oxides (NOx) from Stationary Sources", "EPA", "40 CFR Part 60, Method 7", "ppmv"), TestMethodRegistry.m("EPA Method 10", "Carbon Monoxide (CO) from Stationary Sources", "EPA", "40 CFR Part 60, Method 10", "ppmv"), TestMethodRegistry.m("EPA Method 5", "Particulate Matter from Stationary Sources", "EPA", "40 CFR Part 60, Method 5", "mg/Nm\u00b3"), TestMethodRegistry.m("SNI 19-7117.7", "Cara uji emisi sumber tidak bergerak \u2014 NO2", "SNI", "SNI 19-7117.7-2005", "mg/Nm\u00b3"), TestMethodRegistry.m("SNI 19-7117.3", "Cara uji emisi sumber tidak bergerak \u2014 SO2", "SNI", "SNI 19-7117.3-2005", "mg/Nm\u00b3"), TestMethodRegistry.m("PermenLHK 13/2009", "Baku Mutu Emisi Sumber Tidak Bergerak", "Regulator", "PermenLHK 13/2009", "-"));
        TestMethodRegistry.put("env-routine", emission);
        TestMethodRegistry.put("env-co2-vent", emission);
        TestMethodRegistry.put("env-flare", emission);
        TestMethodRegistry.put("env-gas-turbine", emission);
        TestMethodRegistry.put("env-incinerator", emission);
        TestMethodRegistry.put("env-boiler", emission);
        TestMethodRegistry.put("shiftlog-entry", Arrays.asList(TestMethodRegistry.m("Internal", "Shift Log Entry", "Internal", "Badak LNG SOP", "-")));
        TestMethodRegistry.put("shiftlog-comments", Arrays.asList(TestMethodRegistry.m("Internal", "Shift Comment Log", "Internal", "Badak LNG SOP", "-")));
        TestMethodRegistry.put("shiftlog-specification", Arrays.asList(TestMethodRegistry.m("Internal", "Log Specification Master", "Internal", "Badak LNG SOP", "-")));
        TestMethodRegistry.put("activity-wet-gas", Arrays.asList(TestMethodRegistry.m("Internal", "Wet & Gas Activity Tally", "Internal", "Badak LNG SOP", "count")));
        TestMethodRegistry.put("activity-lab-comments", Arrays.asList(TestMethodRegistry.m("Internal", "Lab Comment Log", "Internal", "Badak LNG SOP", "-")));
        TestMethodRegistry.put("rls-request", Arrays.asList(TestMethodRegistry.m("ISO/IEC 17025", "Sample Request Process", "ISO", "ISO/IEC 17025:2017 \u00a77.4", "-")));
        TestMethodRegistry.put("rls-list", Arrays.asList(TestMethodRegistry.m("ISO/IEC 17025", "Sample Evaluation Process", "ISO", "ISO/IEC 17025:2017 \u00a77.4", "-")));
        TestMethodRegistry.put("rls-evaluate", Arrays.asList(TestMethodRegistry.m("ISO/IEC 17025", "Result Evaluation/Reporting", "ISO", "ISO/IEC 17025:2017 \u00a77.8", "-")));
        TestMethodRegistry.put("sampling-lo-request", Arrays.asList(TestMethodRegistry.m("GIIGNL", "Loading Order \u2014 LNG Custody Transfer", "GIIGNL", "GIIGNL CT 6.0:2020", "-"), TestMethodRegistry.m("ISO 8943", "LNG Sampling Procedure", "ISO", "ISO 8943:2007", "-")));
    }

    public static final class TestMethod {
        private final String code;
        private final String name;
        private final String standardBody;
        private final String reference;
        private final String defaultUnit;

        public TestMethod(String code, String name, String standardBody, String reference, String defaultUnit) {
            this.code = code;
            this.name = name;
            this.standardBody = standardBody;
            this.reference = reference;
            this.defaultUnit = defaultUnit;
        }

        public String code() { return this.code; }
        public String name() { return this.name; }
        public String standardBody() { return this.standardBody; }
        public String reference() { return this.reference; }
        public String defaultUnit() { return this.defaultUnit; }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof TestMethod)) return false;
            TestMethod that = (TestMethod) o;
            return java.util.Objects.equals(this.code, that.code)
                && java.util.Objects.equals(this.name, that.name)
                && java.util.Objects.equals(this.standardBody, that.standardBody)
                && java.util.Objects.equals(this.reference, that.reference)
                && java.util.Objects.equals(this.defaultUnit, that.defaultUnit);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(code, name, standardBody, reference, defaultUnit);
        }

        @Override
        public String toString() {
            return "TestMethod[" + "code=" + this.code + ", " + "name=" + this.name + ", " + "standardBody=" + this.standardBody + ", " + "reference=" + this.reference + ", " + "defaultUnit=" + this.defaultUnit + "]";
        }
    }
}

