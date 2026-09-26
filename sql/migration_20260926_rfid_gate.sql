-- =============================================================================
-- Migrasi Skema Oracle: Modul RFID Gate & Movement (/rfid)
-- Tanggal: 26 September 2026
-- Isi: tabel rfid_tag, rfid_movement, rfid_gate_event + sequence + index.
-- Idempoten: aman dijalankan berulang (cek user_tables / user_sequences /
-- user_constraints / user_indexes lebih dulu). Harus dijalankan SEBELUM war
-- baru dideploy (ddl-auto=validate -- aplikasi gagal boot bila tabel belum ada).
-- Rujukan entitas: BlimsRfidTag, BlimsRfidMovement, BlimsRfidGateEvent.
-- =============================================================================

-- ---------- sequence ----------
DECLARE
  v_count NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_count FROM user_sequences WHERE sequence_name = 'SEQ_RFID_TAG';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'CREATE SEQUENCE seq_rfid_tag START WITH 1 INCREMENT BY 1 NOCACHE';
  END IF;

  SELECT COUNT(*) INTO v_count FROM user_sequences WHERE sequence_name = 'SEQ_RFID_MOVEMENT';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'CREATE SEQUENCE seq_rfid_movement START WITH 1 INCREMENT BY 1 NOCACHE';
  END IF;

  SELECT COUNT(*) INTO v_count FROM user_sequences WHERE sequence_name = 'SEQ_RFID_GATE_EVENT';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'CREATE SEQUENCE seq_rfid_gate_event START WITH 1 INCREMENT BY 1 NOCACHE';
  END IF;
END;
/

-- ---------- tabel ----------
DECLARE
  v_count NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_count FROM user_tables WHERE table_name = 'RFID_TAG';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'CREATE TABLE rfid_tag (
      id           NUMBER(19,0)     NOT NULL PRIMARY KEY,
      epc          VARCHAR2(64)     NOT NULL,
      object_type  VARCHAR2(10)     NOT NULL,
      object_id    NUMBER(19,0)     NOT NULL,
      label        VARCHAR2(250),
      note         VARCHAR2(500),
      active       NUMBER(1,0)      NOT NULL,
      created_at   TIMESTAMP,
      created_by   VARCHAR2(120),
      CONSTRAINT uk_rfid_tag_epc UNIQUE (epc)
    )';
  END IF;

  SELECT COUNT(*) INTO v_count FROM user_tables WHERE table_name = 'RFID_MOVEMENT';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'CREATE TABLE rfid_movement (
      id              NUMBER(19,0)  NOT NULL PRIMARY KEY,
      tag_id          NUMBER(19,0)  NOT NULL,
      holder_name     VARCHAR2(150) NOT NULL,
      holder_badge    VARCHAR2(60),
      purpose         VARCHAR2(500),
      authorized_by   VARCHAR2(120),
      checkout_at     TIMESTAMP     NOT NULL,
      expected_return DATE,
      returned_at     TIMESTAMP,
      status          VARCHAR2(20)  NOT NULL,
      checkout_via    VARCHAR2(20),
      return_via      VARCHAR2(20),
      notes           VARCHAR2(1000),
      CONSTRAINT fk_rfid_mov_tag FOREIGN KEY (tag_id) REFERENCES rfid_tag (id)
    )';
  END IF;

  SELECT COUNT(*) INTO v_count FROM user_tables WHERE table_name = 'RFID_GATE_EVENT';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'CREATE TABLE rfid_gate_event (
      id               NUMBER(19,0) NOT NULL PRIMARY KEY,
      epc              VARCHAR2(64),
      tag_id           NUMBER(19,0),
      object_type      VARCHAR2(10),
      object_label     VARCHAR2(250),
      direction        VARCHAR2(10) NOT NULL,
      result           VARCHAR2(30) NOT NULL,
      reader_id        VARCHAR2(60),
      occurred_at      TIMESTAMP    NOT NULL,
      alarm            NUMBER(1,0)  NOT NULL,
      acknowledged     NUMBER(1,0)  NOT NULL,
      acknowledged_by  VARCHAR2(120),
      acknowledged_at  TIMESTAMP,
      note             VARCHAR2(500),
      CONSTRAINT fk_rfid_gate_tag FOREIGN KEY (tag_id) REFERENCES rfid_tag (id)
    )';
  END IF;
END;
/

-- ---------- index ----------
DECLARE
  v_count NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_count FROM user_indexes WHERE index_name = 'IDX_RFID_TAG_OBJEK';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'CREATE INDEX idx_rfid_tag_objek ON rfid_tag (object_type, object_id)';
  END IF;

  SELECT COUNT(*) INTO v_count FROM user_indexes WHERE index_name = 'IDX_RFID_MOV_TAG';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'CREATE INDEX idx_rfid_mov_tag ON rfid_movement (tag_id)';
  END IF;

  SELECT COUNT(*) INTO v_count FROM user_indexes WHERE index_name = 'IDX_RFID_MOV_STATUS';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'CREATE INDEX idx_rfid_mov_status ON rfid_movement (status)';
  END IF;

  SELECT COUNT(*) INTO v_count FROM user_indexes WHERE index_name = 'IDX_RFID_GATE_ALARM';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'CREATE INDEX idx_rfid_gate_alarm ON rfid_gate_event (alarm, acknowledged)';
  END IF;

  SELECT COUNT(*) INTO v_count FROM user_indexes WHERE index_name = 'IDX_RFID_GATE_WAKTU';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'CREATE INDEX idx_rfid_gate_waktu ON rfid_gate_event (occurred_at)';
  END IF;
END;
/

COMMIT;
