/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.config;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class LabModuleRegistry {
    private static final Map<String, ModuleInfo> MODULES = new LinkedHashMap<String, ModuleInfo>();

    private static void add(String group, String slug, String label, String icon, boolean plant, boolean train, boolean subUnit, String paramLabel, String defaultUnit) {
        MODULES.put(slug, new ModuleInfo(slug, label, icon, group, plant, train, subUnit, paramLabel, defaultUnit));
    }

    public ModuleInfo get(String slug) {
        return MODULES.get(slug);
    }

    public Collection<ModuleInfo> all() {
        return MODULES.values();
    }

    public boolean exists(String slug) {
        return MODULES.containsKey(slug);
    }

    static {
        LabModuleRegistry.add("Shift/Day Log", "shiftlog-entry", "Log Entry", "bi-journal-text", false, false, false, "Log", "");
        LabModuleRegistry.add("Shift/Day Log", "shiftlog-comments", "Log Comments", "bi-chat-square-text", false, false, false, "Shift", "");
        LabModuleRegistry.add("Shift/Day Log", "shiftlog-specification", "Log Specification", "bi-journal-check", false, false, false, "Item", "");
        LabModuleRegistry.add("Water", "water-routine-extra", "Water Routine Extra", "bi-droplet", true, false, true, "Analyzed Item", "mg/L");
        LabModuleRegistry.add("Water", "water-non-routine-extra", "Water Non Routine Extra", "bi-droplet", true, false, true, "Analyzed Item", "mg/L");
        LabModuleRegistry.add("Water", "water-commwaste", "Community & PSF Waste Water", "bi-droplet", false, false, false, "Parameter", "mg/L");
        LabModuleRegistry.add("Water", "water-boiler-graph", "Boiler Water Graph", "bi-graph-up", false, false, true, "Analyzed Item", "mg/L");
        LabModuleRegistry.add("Shipment", "shipment-lng-loading", "LNG Loading Analysis & Operation", "bi-truck", false, false, false, "Ship Name", "");
        LabModuleRegistry.add("Shipment", "shipment-report", "Shipment Report", "bi-file-earmark-text", false, false, false, "Load Date", "");
        LabModuleRegistry.add("Amine", "amine-routine", "Routine Amine", "bi-flask", false, true, false, "Parameter", "ppm");
        LabModuleRegistry.add("Amine", "amine-non-routine", "Non Routine Amine", "bi-flask", false, true, false, "Parameter", "ppm");
        LabModuleRegistry.add("Lube", "lube-routine", "Lube Oil", "bi-droplet-half", false, true, true, "Tag No", "cSt");
        LabModuleRegistry.add("Lube", "lube-routine-extra", "Extra for Routine Sample", "bi-droplet-half", false, true, true, "Tag No", "cSt");
        LabModuleRegistry.add("Lube", "lube-non-routine-extra", "Extra for Non Routine", "bi-droplet-half", false, true, true, "Tag No", "cSt");
        LabModuleRegistry.add("Lube", "lube-sample-location", "Sample Location", "bi-geo-alt", false, true, false, "Location", "");
        LabModuleRegistry.add("Condensate", "condensate-quality", "Routine Condensate Quality", "bi-thermometer-half", false, false, false, "Parameter", "");
        LabModuleRegistry.add("Activities", "activity-wet-gas", "Wet & Gas Activities", "bi-activity", false, false, false, "Activity", "count");
        LabModuleRegistry.add("Activities", "activity-lab-comments", "Lab Comments", "bi-chat-left-text", false, false, false, "Comment", "");
        LabModuleRegistry.add("Environment", "env-routine", "Environment Routine Analysis", "bi-tree", false, false, false, "Parameter", "mg/Nm\u00b3");
        LabModuleRegistry.add("Environment", "env-co2-vent", "Gas Emission Analysis - CO2 Vent Stacks", "bi-cloud-fog", false, false, true, "Stack", "mg/Nm\u00b3");
        LabModuleRegistry.add("Environment", "env-flare", "Gas Emission Analysis - Flares", "bi-fire", false, false, true, "Flare", "mg/Nm\u00b3");
        LabModuleRegistry.add("Environment", "env-gas-turbine", "Gas Emission Analysis - Gas Turbine", "bi-gear-wide-connected", false, false, true, "Turbine", "mg/Nm\u00b3");
        LabModuleRegistry.add("Environment", "env-incinerator", "Gas Emission Analysis - Incinerator", "bi-fire", false, false, true, "Incinerator", "mg/Nm\u00b3");
        LabModuleRegistry.add("Environment", "env-boiler", "Gas Emission Analysis - Boilers", "bi-thermometer-sun", false, false, true, "Boiler", "mg/Nm\u00b3");
        LabModuleRegistry.add("Gas", "gas-routine", "Process Entry for Routine Sample", "bi-cloud", false, true, true, "Sample Point", "");
        LabModuleRegistry.add("Gas", "gas-extra", "Process Entry for Extra Sample", "bi-cloud", false, true, true, "Sample Point", "");
        LabModuleRegistry.add("Gas", "gas-routine-schedule", "Routine Schedule", "bi-calendar-week", false, true, false, "Sample Point", "");
        LabModuleRegistry.add("Gas", "gas-sample-points", "Sample Points (Master)", "bi-pin-map", false, false, true, "Code", "");
        LabModuleRegistry.add("Gas", "gas-fuel-gas", "Fuel Gas Parameters", "bi-cloud", false, false, false, "Parameter", "");
        LabModuleRegistry.add("Gas", "gas-lng-lrsu", "LNG LRSU", "bi-cloud", false, false, false, "Component", "mol%");
        LabModuleRegistry.add("Gas", "gas-lng-tanks", "LNG Tanks", "bi-cloud", false, false, true, "Tank", "mol%");
        LabModuleRegistry.add("Gas", "gas-lpg-tanks", "LPG Tanks", "bi-cloud", false, false, true, "Tank", "mol%");
        LabModuleRegistry.add("Gas", "gas-lpg-mcr", "LPG MCR", "bi-cloud", false, true, false, "Component", "mol%");
        LabModuleRegistry.add("Gas", "gas-btex", "BTEX Analysis", "bi-cloud", false, false, false, "Component", "ppm");
        LabModuleRegistry.add("RLS Online", "rls-request", "Request Form", "bi-clipboard-plus", false, false, false, "Request Code", "");
        LabModuleRegistry.add("RLS Online", "rls-list", "RLS List", "bi-list-check", false, false, false, "Request Code", "");
        LabModuleRegistry.add("RLS Online", "rls-evaluate", "Evaluate", "bi-clipboard-check", false, false, false, "Result", "");
        LabModuleRegistry.add("Sampling", "sampling-lo-request", "LO Request", "bi-droplet-fill", false, false, false, "LO Code", "");
    }

    public static final class ModuleInfo {
        private final String slug;
        private final String label;
        private final String icon;
        private final String group;
        private final boolean hasPlant;
        private final boolean hasTrain;
        private final boolean hasSubUnit;
        private final String parameterLabel;
        private final String defaultUnit;

        public ModuleInfo(String slug, String label, String icon, String group, boolean hasPlant, boolean hasTrain, boolean hasSubUnit, String parameterLabel, String defaultUnit) {
            this.slug = slug;
            this.label = label;
            this.icon = icon;
            this.group = group;
            this.hasPlant = hasPlant;
            this.hasTrain = hasTrain;
            this.hasSubUnit = hasSubUnit;
            this.parameterLabel = parameterLabel;
            this.defaultUnit = defaultUnit;
        }

        public String slug() { return this.slug; }
        public String label() { return this.label; }
        public String icon() { return this.icon; }
        public String group() { return this.group; }
        public boolean hasPlant() { return this.hasPlant; }
        public boolean hasTrain() { return this.hasTrain; }
        public boolean hasSubUnit() { return this.hasSubUnit; }
        public String parameterLabel() { return this.parameterLabel; }
        public String defaultUnit() { return this.defaultUnit; }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ModuleInfo)) return false;
            ModuleInfo that = (ModuleInfo) o;
            return java.util.Objects.equals(this.slug, that.slug)
                && java.util.Objects.equals(this.label, that.label)
                && java.util.Objects.equals(this.icon, that.icon)
                && java.util.Objects.equals(this.group, that.group)
                && this.hasPlant == that.hasPlant
                && this.hasTrain == that.hasTrain
                && this.hasSubUnit == that.hasSubUnit
                && java.util.Objects.equals(this.parameterLabel, that.parameterLabel)
                && java.util.Objects.equals(this.defaultUnit, that.defaultUnit);
        }

        @Override
        public int hashCode() {
            return java.util.Objects.hash(slug, label, icon, group, hasPlant, hasTrain, hasSubUnit, parameterLabel, defaultUnit);
        }

        @Override
        public String toString() {
            return "ModuleInfo[" + "slug=" + this.slug + ", " + "label=" + this.label + ", " + "icon=" + this.icon + ", " + "group=" + this.group + ", " + "hasPlant=" + this.hasPlant + ", " + "hasTrain=" + this.hasTrain + ", " + "hasSubUnit=" + this.hasSubUnit + ", " + "parameterLabel=" + this.parameterLabel + ", " + "defaultUnit=" + this.defaultUnit + "]";
        }
    }
}

