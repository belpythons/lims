/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.validation.constraints.NotBlank;
import java.time.LocalDateTime;

@Entity
@Table(name="racks")
public class Rack {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="racks_seq")
    @SequenceGenerator(name="racks_seq", sequenceName="SEQ_RACKS", allocationSize=1)
    private Long id;
    @NotBlank
    @Column(name="rack_code", unique=true, nullable=false, length=20)
    private String rackCode;
    @NotBlank
    @Column(name="rack_name", nullable=false, length=100)
    private String rackName;
    @Column(name="location", length=100)
    private String location;
    @Column(name="room", length=50)
    private String room;
    @Column(name="shelf_count")
    private Integer shelfCount;
    @Column(name="created_at")
    private LocalDateTime createdAt;

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static RackBuilder builder() {
        return new RackBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getRackCode() {
        return this.rackCode;
    }

    public String getRackName() {
        return this.rackName;
    }

    public String getLocation() {
        return this.location;
    }

    public String getRoom() {
        return this.room;
    }

    public Integer getShelfCount() {
        return this.shelfCount;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setRackCode(String rackCode) {
        this.rackCode = rackCode;
    }

    public void setRackName(String rackName) {
        this.rackName = rackName;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setRoom(String room) {
        this.room = room;
    }

    public void setShelfCount(Integer shelfCount) {
        this.shelfCount = shelfCount;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Rack() {
        this.createdAt = Rack.$default$createdAt();
    }

    public Rack(Long id, String rackCode, String rackName, String location, String room, Integer shelfCount, LocalDateTime createdAt) {
        this.id = id;
        this.rackCode = rackCode;
        this.rackName = rackName;
        this.location = location;
        this.room = room;
        this.shelfCount = shelfCount;
        this.createdAt = createdAt;
    }

    public static class RackBuilder {
        private Long id;
        private String rackCode;
        private String rackName;
        private String location;
        private String room;
        private Integer shelfCount;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;

        RackBuilder() {
        }

        public RackBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public RackBuilder rackCode(String rackCode) {
            this.rackCode = rackCode;
            return this;
        }

        public RackBuilder rackName(String rackName) {
            this.rackName = rackName;
            return this;
        }

        public RackBuilder location(String location) {
            this.location = location;
            return this;
        }

        public RackBuilder room(String room) {
            this.room = room;
            return this;
        }

        public RackBuilder shelfCount(Integer shelfCount) {
            this.shelfCount = shelfCount;
            return this;
        }

        public RackBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public Rack build() {
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = Rack.$default$createdAt();
            }
            return new Rack(this.id, this.rackCode, this.rackName, this.location, this.room, this.shelfCount, createdAt$value);
        }

        public String toString() {
            return "Rack.RackBuilder(id=" + this.id + ", rackCode=" + this.rackCode + ", rackName=" + this.rackName + ", location=" + this.location + ", room=" + this.room + ", shelfCount=" + this.shelfCount + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ")";
        }
    }
}

