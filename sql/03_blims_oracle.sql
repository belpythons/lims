-- DDL Oracle B-LIMS -- DIHASILKAN, JANGAN DISUNTING TANGAN.
-- Dibuat oleh: mvn -o test -Dtest=BuatDdlOracleTest -Dblims.buat-ddl=<berkas>
-- Sumber kebenarannya kelas @Entity, bukan berkas ini. Jalankan ulang
-- pembuatnya setiap kali ada perubahan entity.
-- Dihasilkan: 24 Agustus 2026, dari 54 entity (57 tabel, 44 sequence).

create sequence seq_activity_logs start with 1 increment by  1;
create sequence seq_app_job start with 1 increment by  1;
create sequence seq_app_menu start with 1 increment by  1;
create sequence seq_app_page start with 1 increment by  1;
create sequence seq_app_role start with 1 increment by  1;
create sequence seq_blims_gc_run start with 1 increment by  1;
create sequence seq_blims_master_item start with 1 increment by  1;
create sequence seq_blims_runsheet start with 1 increment by  1;
create sequence seq_blims_sample start with 1 increment by  1;
create sequence seq_blims_sample_test start with 1 increment by  1;
create sequence seq_categories start with 1 increment by  1;
create sequence seq_chat_messages start with 1 increment by  1;
create sequence seq_equipment start with 1 increment by  1;
create sequence seq_helpdesk_tickets start with 1 increment by  1;
create sequence seq_items start with 1 increment by  1;
create sequence seq_lab_area start with 1 increment by  1;
create sequence seq_lab_detail_area start with 1 increment by  1;
create sequence seq_lab_feedback start with 1 increment by  1;
create sequence seq_lab_module_record start with 1 increment by  1;
create sequence seq_lab_news start with 1 increment by  1;
create sequence seq_lab_number_sequence start with 1 increment by  1;
create sequence seq_lab_parameter start with 1 increment by  1;
create sequence seq_lab_routine_schedule start with 1 increment by  1;
create sequence seq_lab_sample start with 1 increment by  1;
create sequence seq_lab_sample_batch start with 1 increment by  1;
create sequence seq_lab_sample_test start with 1 increment by  1;
create sequence seq_lab_sample_type start with 1 increment by  1;
create sequence seq_lab_shift_routine start with 1 increment by  1;
create sequence seq_lab_sub_unit start with 1 increment by  1;
create sequence seq_lab_substance start with 1 increment by  1;
create sequence seq_lab_unit start with 1 increment by  1;
create sequence seq_lab_worker start with 1 increment by  1;
create sequence seq_lhu_details start with 1 increment by  1;
create sequence seq_lhu_forms start with 1 increment by  1;
create sequence seq_maintenance_logs start with 1 increment by  1;
create sequence seq_procedures start with 1 increment by  1;
create sequence seq_racks start with 1 increment by  1;
create sequence seq_rls_parameters start with 1 increment by  1;
create sequence seq_rls_requests start with 1 increment by  1;
create sequence seq_roles start with 1 increment by  1;
create sequence seq_stock_transactions start with 1 increment by  1;
create sequence seq_suppliers start with 1 increment by  1;
create sequence seq_users start with 1 increment by  1;
create sequence seq_water_routine start with 1 increment by  1;

    create table activity_logs (
       id number(19,0) not null,
        action varchar2(50 char) not null,
        created_at timestamp not null,
        description varchar2(500 char),
        ip_address varchar2(45 char),
        page_url varchar2(500 char),
        username varchar2(50 char) not null,
        primary key (id)
    );

    create table app_cat (
       cat_type varchar2(50 char) not null,
        cat_value varchar2(50 char) not null,
        cat_label varchar2(200 char) not null,
        cat_other1 varchar2(200 char),
        cat_other2 varchar2(200 char),
        cat_other3 varchar2(200 char),
        cat_other4 varchar2(200 char),
        cat_other5 varchar2(200 char),
        is_active varchar2(1 char) not null,
        order_by number(10,0),
        primary key (cat_type, cat_value)
    );

    create table app_error (
       error_id varchar2(25 char) not null,
        added_by varchar2(50 char),
        error_ip varchar2(50 char),
        error_log varchar2(4000 char),
        error_time timestamp not null,
        error_type varchar2(100 char),
        error_url varchar2(500 char),
        is_solved varchar2(1 char) not null,
        solved_by varchar2(50 char),
        solved_note varchar2(1000 char),
        solved_time timestamp,
        primary key (error_id)
    );

    create table app_file (
       file_id varchar2(36 char) not null,
        file_data blob not null,
        file_name varchar2(255 char) not null,
        file_size double precision not null,
        file_type varchar2(100 char) not null,
        ref_id varchar2(100 char),
        primary key (file_id)
    );

    create table app_job (
       job_id number(19,0) not null,
        created_by varchar2(50 char),
        created_date timestamp,
        updated_by varchar2(50 char),
        updated_date timestamp,
        job_desc varchar2(128 char) not null,
        job_schedule varchar2(8 char) not null,
        job_syntax varchar2(128 char) not null,
        primary key (job_id)
    );

    create table app_log (
       log_id varchar2(36 char) not null,
        added_by varchar2(50 char),
        added_date timestamp,
        log_action varchar2(50 char) not null,
        log_detail varchar2(4000 char),
        log_ip varchar2(50 char),
        log_module varchar2(100 char),
        ref_id number(19,0),
        ref_type varchar2(50 char),
        primary key (log_id)
    );

    create table app_mail (
       mail_id varchar2(25 char) not null,
        created_date timestamp not null,
        mail_bcc varchar2(2000 char),
        mail_body varchar2(4000 char) not null,
        mail_cc varchar2(2000 char),
        mail_error varchar2(4000 char),
        mail_key varchar2(100 char),
        mail_retry number(10,0) not null,
        mail_sent timestamp,
        mail_subject varchar2(500 char) not null,
        mail_to varchar2(2000 char),
        primary key (mail_id)
    );

    create table app_menu (
       menu_id number(19,0) not null,
        created_by varchar2(50 char),
        created_date timestamp,
        updated_by varchar2(50 char),
        updated_date timestamp,
        active_flag varchar2(1 char) not null,
        menu_icon varchar2(50 char),
        menu_name varchar2(100 char) not null,
        menu_order number(10,0),
        page_id number(19,0),
        parent_menu_id number(19,0),
        primary key (menu_id)
    );

    create table app_page (
       page_id number(19,0) not null,
        created_by varchar2(50 char),
        created_date timestamp,
        updated_by varchar2(50 char),
        updated_date timestamp,
        active_flag varchar2(1 char) not null,
        page_desc varchar2(300 char),
        page_name varchar2(100 char) not null,
        page_url varchar2(200 char) not null,
        primary key (page_id)
    );

    create table app_parameter (
       param_id varchar2(50 char) not null,
        param_desc varchar2(200 char),
        param_value varchar2(500 char),
        updated_by varchar2(50 char),
        updated_date timestamp,
        primary key (param_id)
    );

    create table app_role (
       role_id number(19,0) not null,
        created_by varchar2(50 char),
        created_date timestamp,
        updated_by varchar2(50 char),
        updated_date timestamp,
        active_flag varchar2(1 char) not null,
        role_desc varchar2(200 char),
        role_name varchar2(50 char) not null,
        primary key (role_id)
    );

    create table app_role_menu (
       menu_id number(19,0) not null,
        role_id number(19,0) not null,
        added_by varchar2(50 char),
        added_date timestamp,
        primary key (menu_id, role_id)
    );

    create table app_role_page (
       page_id number(19,0) not null,
        role_id number(19,0) not null,
        added_by varchar2(50 char),
        added_date timestamp,
        action_code varchar2(500 char) not null,
        primary key (page_id, role_id)
    );

    create table app_user (
       user_id varchar2(36 char) not null,
        created_by varchar2(50 char),
        created_date timestamp,
        updated_by varchar2(50 char),
        updated_date timestamp,
        active_flag varchar2(1 char) not null,
        auth_type varchar2(10 char) not null,
        email varchar2(100 char),
        full_name varchar2(100 char),
        password varchar2(100 char),
        username varchar2(50 char) not null,
        primary key (user_id)
    );

    create table app_user_role (
       role_id number(19,0) not null,
        user_id varchar2(255 char) not null,
        added_by varchar2(50 char),
        added_date timestamp,
        primary key (role_id, user_id)
    );

    create table blims_gc_run (
       id number(19,0) not null,
        berkas varchar2(300 char),
        dipakai number(1,0) not null,
        diunggah_oleh varchar2(60 char),
        diunggah_pada timestamp,
        evaluasi varchar2(60 char),
        evaluasi_catatan varchar2(300 char),
        hhv_hitung_ulang varchar2(40 char),
        instrumen varchar2(60 char),
        kalibrasi_terakhir varchar2(60 char),
        manual_mod number(1,0) not null,
        metode varchar2(120 char),
        nama_sample varchar2(120 char),
        nilai varchar2(2000 char),
        sample_id number(19,0) not null,
        tanggal_injeksi varchar2(60 char),
        total_hhv varchar2(40 char),
        total_norm varchar2(40 char),
        urutan number(10,0) not null,
        primary key (id)
    );

    create table blims_master_item (
       id number(19,0) not null,
        c1 varchar2(255 char),
        c2 varchar2(255 char),
        c3 varchar2(255 char),
        c4 varchar2(255 char),
        c5 varchar2(255 char),
        c6 varchar2(255 char),
        c7 varchar2(255 char),
        c8 varchar2(255 char),
        c9 varchar2(255 char),
        code varchar2(120 char),
        description varchar2(1000 char),
        module varchar2(30 char) not null,
        name varchar2(250 char),
        num1 double precision,
        num2 double precision,
        order_no number(10,0),
        parent_id number(19,0),
        status varchar2(255 char),
        primary key (id)
    );

    create table blims_runsheet (
       id number(19,0) not null,
        analyst varchar2(255 char),
        date_created date,
        instrument varchar2(255 char),
        run_code varchar2(40 char) not null,
        runsheet_type varchar2(255 char),
        status varchar2(255 char),
        test_code varchar2(255 char),
        primary key (id)
    );

    create table blims_sample (
       id number(19,0) not null,
        amount_of_sample number(10,0),
        analysis_type varchar2(255 char),
        analyst varchar2(255 char),
        approval_mail_status varchar2(300 char),
        approved_at timestamp,
        approved_by varchar2(255 char),
        attachment_name varchar2(255 char),
        attachment_path varchar2(255 char),
        available_date date,
        batch_code varchar2(255 char),
        container_type varchar2(255 char),
        courier varchar2(255 char),
        date_of_sampling date,
        description varchar2(2000 char),
        due_date date,
        final_approver_email varchar2(255 char),
        final_approver_name varchar2(255 char),
        final_approver_nik varchar2(255 char),
        final_approver_nik_list varchar2(200 char),
        final_approver_position varchar2(255 char),
        final_mail_status varchar2(300 char),
        high_priority number(1,0) not null,
        issue_date date,
        location varchar2(255 char),
        lot_number varchar2(255 char),
        notes varchar2(4000 char),
        plant varchar2(255 char),
        prepared_at timestamp,
        priority varchar2(255 char),
        quote_reference varchar2(255 char),
        received_at timestamp,
        registered_at timestamp,
        registered_by varchar2(255 char),
        sample_code varchar2(30 char) not null,
        sample_size double precision,
        sample_type varchar2(255 char),
        selective_testing number(1,0) not null,
        site varchar2(255 char),
        size_unit varchar2(255 char),
        source varchar2(255 char),
        status varchar2(255 char),
        storage_location varchar2(255 char),
        sub_unit varchar2(255 char),
        submitted_at timestamp,
        submitted_by varchar2(255 char),
        submitter_code varchar2(255 char),
        submitter_email varchar2(255 char),
        submitter_nik varchar2(255 char),
        submitter_phone varchar2(255 char),
        substance_code varchar2(255 char),
        superior_approved_at timestamp,
        superior_approved_by varchar2(255 char),
        superior_email varchar2(255 char),
        superior_name varchar2(255 char),
        superior_nik varchar2(255 char),
        superior_nik_list varchar2(200 char),
        superior_note varchar2(500 char),
        superior_position varchar2(255 char),
        target_completion_date date,
        target_completion_time varchar2(255 char),
        time_sampled varchar2(255 char),
        unit_name varchar2(255 char),
        primary key (id)
    );

    create table blims_sample_test (
       id number(19,0) not null,
        attachment_name varchar2(255 char),
        attachment_path varchar2(255 char),
        description varchar2(255 char),
        entered_at timestamp,
        entered_by varchar2(255 char),
        in_service number(1,0) not null,
        instrument varchar2(255 char),
        metode_uji varchar2(255 char),
        order_no number(10,0),
        raw_data_history varchar2(2000 char),
        remark varchar2(1000 char),
        result varchar2(255 char),
        result_initial varchar2(255 char),
        result_resampling varchar2(255 char),
        result_units varchar2(255 char),
        status varchar2(255 char),
        test_code varchar2(255 char),
        validated_at timestamp,
        validated_by varchar2(255 char),
        validation_required number(1,0) not null,
        sample_id number(19,0) not null,
        primary key (id)
    );

    create table categories (
       id number(19,0) not null,
        created_at timestamp,
        description varchar2(255 char),
        name varchar2(100 char) not null,
        primary key (id)
    );

    create table chat_messages (
       id number(19,0) not null,
        created_at timestamp not null,
        entity_code varchar2(50 char),
        intent varchar2(50 char),
        message varchar2(2000 char) not null,
        response varchar2(4000 char),
        sender_type varchar2(10 char) not null,
        user_id number(19,0) not null,
        primary key (id)
    );

    create table equipment (
       id number(19,0) not null,
        asset_number varchar2(50 char),
        brand varchar2(100 char),
        calibration_certificate varchar2(100 char),
        calibration_date date,
        created_at timestamp,
        equipment_code varchar2(50 char) not null,
        equipment_name varchar2(200 char) not null,
        location varchar2(100 char),
        model varchar2(100 char),
        next_calibration_date date,
        serial_number varchar2(100 char),
        status varchar2(20 char) not null,
        primary key (id)
    );

    create table helpdesk_tickets (
       id number(19,0) not null,
        category varchar2(20 char) not null,
        created_at timestamp,
        description varchar2(2000 char) not null,
        priority varchar2(15 char) not null,
        resolution varchar2(2000 char),
        resolved_at timestamp,
        status varchar2(15 char) not null,
        subject varchar2(200 char) not null,
        ticket_code varchar2(50 char) not null,
        assignee_id number(19,0),
        reporter_id number(19,0) not null,
        primary key (id)
    );

    create table items (
       id number(19,0) not null,
        barcode varchar2(100 char) not null,
        batch_number varchar2(50 char),
        certificate_number varchar2(100 char),
        created_at timestamp,
        current_stock number(10,0) not null,
        description varchar2(500 char),
        expiry_date date,
        is_active number(1,0),
        is_deleted number(1,0),
        item_code varchar2(50 char) not null,
        item_name varchar2(200 char) not null,
        maximum_stock number(10,0),
        minimum_stock number(10,0) not null,
        position_number varchar2(10 char),
        price_per_unit double precision,
        shelf_number varchar2(10 char),
        specification varchar2(100 char),
        storage_condition varchar2(100 char),
        unit varchar2(20 char) not null,
        updated_at timestamp,
        category_id number(19,0),
        created_by_user_id number(19,0),
        rack_id number(19,0),
        supplier_id number(19,0),
        primary key (id)
    );

    create table lab_area (
       id number(19,0) not null,
        is_active number(1,0),
        description varchar2(300 char),
        name varchar2(120 char) not null,
        sort_order number(10,0),
        primary key (id)
    );

    create table lab_detail_area (
       id number(19,0) not null,
        is_active number(1,0),
        name varchar2(120 char) not null,
        sort_order number(10,0),
        area_id number(19,0) not null,
        primary key (id)
    );

    create table lab_feedback (
       id number(19,0) not null,
        created_at timestamp,
        email varchar2(120 char),
        message CLOB,
        name varchar2(120 char),
        is_read number(1,0),
        subject varchar2(120 char),
        primary key (id)
    );

    create table lab_module_record (
       id number(19,0) not null,
        analyst varchar2(80 char),
        analyzed_at timestamp,
        approved_at timestamp,
        approved_by varchar2(80 char),
        created_at timestamp,
        created_by varchar2(80 char),
        measurement_uncertainty double precision,
        method_reference varchar2(100 char),
        module_slug varchar2(80 char) not null,
        notes varchar2(1000 char),
        parameter_name varchar2(120 char),
        plant varchar2(50 char),
        received_at timestamp,
        rejection_reason varchar2(500 char),
        reviewed_at timestamp,
        reviewer varchar2(80 char),
        sample_code varchar2(40 char),
        sample_source varchar2(200 char),
        sampled_at timestamp,
        sampled_by varchar2(80 char),
        shift varchar2(10 char),
        shift_date date not null,
        status varchar2(20 char) not null,
        sub_unit varchar2(80 char),
        test_method varchar2(60 char),
        train varchar2(50 char),
        value_actual double precision,
        value_max double precision,
        value_min double precision,
        value_unit varchar2(30 char),
        primary key (id)
    );

    create table lab_news (
       id number(19,0) not null,
        is_active number(1,0),
        body CLOB,
        category varchar2(60 char),
        image_url varchar2(400 char),
        published_at timestamp,
        sort_order number(10,0),
        summary varchar2(400 char),
        title varchar2(200 char) not null,
        primary key (id)
    );

    create table lab_number_sequence (
       id number(19,0) not null,
        format varchar2(120 char),
        last_number number(19,0) not null,
        pad_width number(10,0) not null,
        period_month number(10,0) not null,
        period_year number(10,0) not null,
        prefix varchar2(30 char),
        seq_group varchar2(60 char) not null,
        updated_at timestamp,
        primary key (id)
    );

    create table lab_parameter (
       id number(19,0) not null,
        is_active number(1,0),
        lower_limit double precision,
        name varchar2(150 char) not null,
        sort_order number(10,0),
        test_method varchar2(120 char),
        unit varchar2(30 char),
        upper_limit double precision,
        substance_id number(19,0) not null,
        primary key (id)
    );

    create table lab_routine_schedule (
       id number(19,0) not null,
        is_active number(1,0),
        day_of_week varchar2(12 char) not null,
        shift varchar2(12 char) not null,
        substance_id number(19,0) not null,
        primary key (id)
    );

    create table lab_routine_schedule_param (
       schedule_id number(19,0) not null,
        parameter_id number(19,0) not null,
        primary key (schedule_id, parameter_id)
    );

    create table lab_sample (
       id number(19,0) not null,
        amount_of_sample number(10,0),
        attachment_path varchar2(300 char),
        auto_prepare number(1,0),
        auto_receive number(1,0),
        available_date date,
        condition_note varchar2(300 char),
        condition_ok number(1,0),
        container_type varchar2(80 char),
        courier varchar2(80 char),
        created_at timestamp,
        date_of_sampling date,
        description varchar2(500 char),
        due_date date,
        instrument varchar2(120 char),
        lot_number varchar2(60 char),
        report_sent number(1,0),
        reported_at timestamp,
        sample_code varchar2(40 char),
        sample_size double precision,
        sample_unit varchar2(20 char),
        site varchar2(80 char),
        status varchar2(20 char),
        storage_location varchar2(150 char),
        target_completion timestamp,
        time_of_sampling date,
        urgency varchar2(20 char),
        analyst_id number(19,0),
        batch_id number(19,0),
        plant_id number(19,0),
        sample_type_id number(19,0),
        source_location_id number(19,0),
        sub_unit_id number(19,0),
        substance_id number(19,0),
        unit_id number(19,0),
        primary key (id)
    );

    create table lab_sample_batch (
       id number(19,0) not null,
        batch_code varchar2(40 char),
        category varchar2(20 char),
        created_at timestamp,
        created_by varchar2(60 char),
        issue_date date,
        request_type varchar2(20 char),
        rls_number varchar2(40 char),
        sample_date date,
        shift varchar2(12 char),
        submitter_id number(19,0),
        primary key (id)
    );

    create table lab_sample_test (
       id number(19,0) not null,
        approved_at timestamp,
        approved_by varchar2(60 char),
        entered_at timestamp,
        entered_by varchar2(60 char),
        raw_data CLOB,
        raw_data_history CLOB,
        remark varchar2(400 char),
        result_text varchar2(120 char),
        result_value double precision,
        status varchar2(20 char),
        validated_at timestamp,
        validated_by varchar2(60 char),
        parameter_id number(19,0),
        sample_id number(19,0),
        primary key (id)
    );

    create table lab_sample_type (
       id number(19,0) not null,
        is_active number(1,0),
        name varchar2(120 char) not null,
        sort_order number(10,0),
        primary key (id)
    );

    create table lab_shift_routine (
       id number(19,0) not null,
        is_active number(1,0),
        shift varchar2(12 char) not null,
        substance_id number(19,0) not null,
        primary key (id)
    );

    create table lab_shift_routine_param (
       shift_routine_id number(19,0) not null,
        parameter_id number(19,0) not null,
        primary key (shift_routine_id, parameter_id)
    );

    create table lab_sub_unit (
       id number(19,0) not null,
        is_active number(1,0),
        code varchar2(40 char),
        name varchar2(120 char) not null,
        sort_order number(10,0),
        unit_id number(19,0) not null,
        primary key (id)
    );

    create table lab_substance (
       id number(19,0) not null,
        is_active number(1,0),
        substance_code varchar2(60 char),
        description varchar2(300 char),
        name varchar2(150 char) not null,
        sort_order number(10,0),
        detail_area_id number(19,0) not null,
        sample_type_id number(19,0),
        sub_unit_id number(19,0),
        unit_id number(19,0),
        primary key (id)
    );

    create table lab_unit (
       id number(19,0) not null,
        is_active number(1,0),
        code varchar2(40 char),
        name varchar2(120 char) not null,
        sort_order number(10,0),
        detail_area_id number(19,0) not null,
        primary key (id)
    );

    create table lab_worker (
       id number(19,0) not null,
        is_active number(1,0),
        department varchar2(120 char),
        jabatan varchar2(120 char),
        name varchar2(120 char) not null,
        nopeg varchar2(30 char),
        section varchar2(120 char),
        primary key (id)
    );

    create table lhu_details (
       id number(19,0) not null,
        max_value number(15,6),
        min_value number(15,6),
        notes varchar2(500 char),
        parameter_code varchar2(30 char) not null,
        parameter_name varchar2(200 char) not null,
        result_status varchar2(20 char),
        sort_order number(10,0),
        standard_value varchar2(100 char),
        test_result varchar2(100 char),
        unit varchar2(50 char),
        lhu_form_id number(19,0) not null,
        primary key (id)
    );

    create table lhu_forms (
       id number(19,0) not null,
        analysis_end_date date,
        analysis_start_date date,
        analyst_sign_date timestamp,
        approver_sign_date timestamp,
        conclusion varchar2(500 char),
        created_at timestamp,
        environmental_condition varchar2(200 char),
        equipment_used varchar2(200 char),
        form_date date not null,
        form_number varchar2(50 char) not null,
        notes varchar2(1000 char),
        received_date date,
        reviewer_sign_date timestamp,
        sample_code varchar2(50 char) not null,
        sample_name varchar2(200 char) not null,
        sample_source varchar2(200 char),
        sample_type varchar2(100 char),
        sampled_by varchar2(100 char),
        sampling_date date,
        sampling_point varchar2(100 char),
        status varchar2(20 char) not null,
        test_method varchar2(200 char),
        test_standard varchar2(200 char),
        updated_at timestamp,
        analyst_id number(19,0),
        approver_id number(19,0),
        reviewer_id number(19,0),
        primary key (id)
    );

    create table maintenance_logs (
       id number(19,0) not null,
        created_at timestamp,
        description varchar2(500 char),
        maintenance_date date not null,
        maintenance_type varchar2(20 char) not null,
        next_maintenance_date date,
        status varchar2(15 char) not null,
        equipment_id number(19,0) not null,
        performed_by number(19,0),
        primary key (id)
    );

    create table procedures (
       id number(19,0) not null,
        created_at timestamp,
        description varchar2(1000 char),
        doc_number varchar2(50 char) not null,
        doc_type varchar2(30 char) not null,
        effective_date date,
        file_path varchar2(255 char),
        is_active number(1,0),
        review_date date,
        revision varchar2(10 char),
        title varchar2(200 char) not null,
        created_by number(19,0),
        primary key (id)
    );

    create table racks (
       id number(19,0) not null,
        created_at timestamp,
        location varchar2(100 char),
        rack_code varchar2(20 char) not null,
        rack_name varchar2(100 char) not null,
        room varchar2(50 char),
        shelf_count number(10,0),
        primary key (id)
    );

    create table rls_parameters (
       id number(19,0) not null,
        max_value number(15,6),
        min_value number(15,6),
        notes varchar2(500 char),
        parameter_code varchar2(30 char) not null,
        parameter_name varchar2(200 char) not null,
        result_status varchar2(20 char),
        sort_order number(10,0),
        standard_value varchar2(100 char),
        test_result varchar2(100 char),
        unit varchar2(50 char),
        rls_request_id number(19,0) not null,
        primary key (id)
    );

    create table rls_requests (
       id number(19,0) not null,
        amount_of_sample varchar2(50 char),
        analyst_notes varchar2(500 char),
        attachment_path varchar2(255 char),
        completed_date timestamp,
        conclusion varchar2(1000 char),
        contact_person varchar2(100 char),
        contact_phone_email varchar2(100 char),
        created_at timestamp,
        file_description varchar2(255 char),
        lab_approve_date timestamp,
        lab_notes varchar2(500 char),
        manager_approve_date timestamp,
        manager_notes varchar2(500 char),
        parameter varchar2(500 char),
        priority varchar2(20 char) not null,
        request_code varchar2(50 char) not null,
        request_date date not null,
        sample_source_detail varchar2(100 char),
        sample_source_type varchar2(20 char),
        sampling_date_time timestamp,
        status varchar2(30 char) not null,
        taken_by varchar2(100 char),
        type_of_sample varchar2(100 char) not null,
        updated_at timestamp,
        validation_date timestamp,
        validation_notes varchar2(500 char),
        verification_date timestamp,
        verification_notes varchar2(500 char),
        analyst_id number(19,0),
        lab_approver_id number(19,0),
        manager_approver_id number(19,0),
        validator_id number(19,0),
        verifier_id number(19,0),
        primary key (id)
    );

    create table roles (
       id number(19,0) not null,
        description varchar2(100 char),
        name varchar2(30 char) not null,
        primary key (id)
    );

    create table stock_transactions (
       id number(19,0) not null,
        batch_number varchar2(50 char),
        expiry_date date,
        lhu_form_id number(19,0),
        notes varchar2(500 char),
        quantity number(10,0) not null,
        reference_number varchar2(50 char),
        stock_after number(10,0),
        stock_before number(10,0),
        transaction_code varchar2(50 char) not null,
        transaction_date timestamp not null,
        transaction_type varchar2(10 char) not null,
        item_id number(19,0) not null,
        supplier_id number(19,0),
        user_id number(19,0) not null,
        primary key (id)
    );

    create table suppliers (
       id number(19,0) not null,
        address varchar2(255 char),
        contact_person varchar2(100 char),
        created_at timestamp,
        email varchar2(100 char),
        phone varchar2(20 char),
        supplier_code varchar2(30 char) not null,
        supplier_name varchar2(150 char) not null,
        primary key (id)
    );

    create table user_roles (
       user_id number(19,0) not null,
        role_id number(19,0) not null,
        primary key (user_id, role_id)
    );

    create table users (
       id number(19,0) not null,
        created_at timestamp,
        department varchar2(50 char),
        email varchar2(100 char),
        employee_id varchar2(30 char),
        enabled number(1,0) not null,
        full_name varchar2(100 char) not null,
        password varchar2(255 char) not null,
        phone varchar2(20 char),
        username varchar2(50 char) not null,
        primary key (id)
    );

    create table water_routine (
       id number(19,0) not null,
        analyst varchar2(80 char),
        analyzed_item varchar2(120 char) not null,
        created_at timestamp,
        created_by varchar2(80 char),
        notes varchar2(500 char),
        plant varchar2(50 char) not null,
        shift varchar2(10 char) not null,
        shift_date date not null,
        sub_unit varchar2(80 char),
        unit varchar2(50 char) not null,
        value_actual double precision not null,
        value_max double precision,
        value_min double precision,
        value_unit varchar2(30 char),
        primary key (id)
    );

    alter table app_role 
       add constraint UK_c9vam58sxsparp1djngaittd6 unique (role_name);

    alter table app_user 
       add constraint UK_3k4cplvh82srueuttfkwnylq0 unique (username);
create index idx_blims_master_module on blims_master_item (module);

    alter table blims_runsheet 
       add constraint UK_6jc3vv6sdfud7ui0xboys4rn8 unique (run_code);

    alter table blims_sample 
       add constraint UK_hw9p1ki3qqfo2rakwy3oqyco4 unique (sample_code);

    alter table categories 
       add constraint UK_t8o6pivur7nn124jehx7cygw5 unique (name);

    alter table equipment 
       add constraint UK_45nvhgtkn6sjr66ml4g1hws1p unique (equipment_code);

    alter table helpdesk_tickets 
       add constraint UK_s9hl5fdaquuis6kn8i1118xch unique (ticket_code);

    alter table items 
       add constraint UK_863wqhi5cukg9lfl6i36lyhfu unique (barcode);

    alter table items 
       add constraint UK_n3wi2ihmiiviolnt3ifaxppsk unique (item_code);
create index idx_lmr_slug_date on lab_module_record (module_slug, shift_date);
create index idx_lmr_sample on lab_module_record (sample_code);
create index idx_lmr_status on lab_module_record (status);

    alter table lab_number_sequence 
       add constraint uk_numseq_group_period unique (seq_group, period_year, period_month);

    alter table lab_sample 
       add constraint UK_2rupxs859vqg502wrwh3t4dp1 unique (sample_code);

    alter table lab_sample_batch 
       add constraint UK_f4gkpjwfjdie3ftuhx1x8dg1m unique (batch_code);

    alter table lhu_forms 
       add constraint UK_ht2airqfrm4xn2a1wirsuqaa6 unique (form_number);

    alter table procedures 
       add constraint UK_5jlednu7tbgbxjuo4ofrowfcj unique (doc_number);

    alter table racks 
       add constraint UK_5utaokgyg9m749jd5s16kv0js unique (rack_code);

    alter table rls_requests 
       add constraint UK_hbad5kociiripj5j9hxidw33d unique (request_code);

    alter table roles 
       add constraint UK_ofx66keruapi6vyqpv6f2or37 unique (name);

    alter table stock_transactions 
       add constraint UK_cqgmwly3i0vfv04v5i9vt5p9n unique (transaction_code);

    alter table suppliers 
       add constraint UK_qlclyj0vn5vwtb86objyhmlkx unique (supplier_code);

    alter table users 
       add constraint UK_d1s31g1a7ilra77m65xmka3ei unique (employee_id);

    alter table users 
       add constraint UK_r43af9ap4edm43mmtq01oddj6 unique (username);

    alter table app_menu 
       add constraint FK97phs2uwtimye4w1onbn4120i 
       foreign key (page_id) 
       references app_page;

    alter table app_menu 
       add constraint FKdjs2mex6ks5qv2qdi24c7swgp 
       foreign key (parent_menu_id) 
       references app_menu;

    alter table app_role_menu 
       add constraint FK3je5sxn5tvcqoc30gg633aaps 
       foreign key (menu_id) 
       references app_menu;

    alter table app_role_menu 
       add constraint FKakrwoey9djdodkn4v17237q0p 
       foreign key (role_id) 
       references app_role;

    alter table app_role_page 
       add constraint FK8yt0eilgxh4x981upixudmcja 
       foreign key (page_id) 
       references app_page;

    alter table app_role_page 
       add constraint FK8ks7hdu8qbwfdxw8itscqg86f 
       foreign key (role_id) 
       references app_role;

    alter table app_user_role 
       add constraint FK6hkq1uibwvjsusnnxrsm1gh83 
       foreign key (role_id) 
       references app_role;

    alter table app_user_role 
       add constraint FKfnlxi1bmv5ao8u3nf30ymq7xa 
       foreign key (user_id) 
       references app_user;

    alter table blims_sample_test 
       add constraint FKs90ljpl41cu01i2v812dabpwr 
       foreign key (sample_id) 
       references blims_sample;

    alter table chat_messages 
       add constraint FK6f0y4l43ihmgfswkgy9yrtjkh 
       foreign key (user_id) 
       references users;

    alter table helpdesk_tickets 
       add constraint FK52uv3kexyghy829h389fkqbg0 
       foreign key (assignee_id) 
       references users;

    alter table helpdesk_tickets 
       add constraint FKkg57g7lgijd256wmg1y8fk661 
       foreign key (reporter_id) 
       references users;

    alter table items 
       add constraint FKjcdcde7htb3tyjgouo4g9xbmr 
       foreign key (category_id) 
       references categories;

    alter table items 
       add constraint FKl9fxv0pltnt0ii59x5tc1nyj1 
       foreign key (created_by_user_id) 
       references users;

    alter table items 
       add constraint FKiq5fw34n78f20l7s721bycp9f 
       foreign key (rack_id) 
       references racks;

    alter table items 
       add constraint FK19no9r2d31i2g27fh8h72xif8 
       foreign key (supplier_id) 
       references suppliers;

    alter table lab_detail_area 
       add constraint FK3by89ya1he8mcfx4uemk84mgs 
       foreign key (area_id) 
       references lab_area;

    alter table lab_parameter 
       add constraint FKoktrwd5dfgolcm2xslmymmo4r 
       foreign key (substance_id) 
       references lab_substance;

    alter table lab_routine_schedule 
       add constraint FKc8w1nrp1fa6g8sois06wgrfk4 
       foreign key (substance_id) 
       references lab_substance;

    alter table lab_routine_schedule_param 
       add constraint FKcsnpdwb0wcgakb2kk7xt4s2y1 
       foreign key (parameter_id) 
       references lab_parameter;

    alter table lab_routine_schedule_param 
       add constraint FKla4se7ibbvaawxl48qoh30b94 
       foreign key (schedule_id) 
       references lab_routine_schedule;

    alter table lab_sample 
       add constraint FKgpbkoe6moe3mo29cyv1hnf5h6 
       foreign key (analyst_id) 
       references users;

    alter table lab_sample 
       add constraint FKfnejtin32ntbit0qv5v5tel5h 
       foreign key (batch_id) 
       references lab_sample_batch;

    alter table lab_sample 
       add constraint FKbnrdtlk82q2rl48nunf15un5g 
       foreign key (plant_id) 
       references lab_detail_area;

    alter table lab_sample 
       add constraint FKe7erj46qpg8ai45k5c1gwipb8 
       foreign key (sample_type_id) 
       references lab_sample_type;

    alter table lab_sample 
       add constraint FK7d8xhq8qiabbi842hx5da4452 
       foreign key (source_location_id) 
       references lab_area;

    alter table lab_sample 
       add constraint FKaqokjhuo13ncq9yw7nmht4d0 
       foreign key (sub_unit_id) 
       references lab_sub_unit;

    alter table lab_sample 
       add constraint FKlab4ngdo6p6ix4kr79jlhfdbw 
       foreign key (substance_id) 
       references lab_substance;

    alter table lab_sample 
       add constraint FK6gnufrejnfs3b8wjp9bjdgi2i 
       foreign key (unit_id) 
       references lab_unit;

    alter table lab_sample_batch 
       add constraint FKjufw8sgk7qa5cek04uksbvubj 
       foreign key (submitter_id) 
       references lab_worker;

    alter table lab_sample_test 
       add constraint FKs2cujo4rk3p3qv70m71dedwn7 
       foreign key (parameter_id) 
       references lab_parameter;

    alter table lab_sample_test 
       add constraint FKs7r5dd6kwkjw0y9utnxo6r49l 
       foreign key (sample_id) 
       references lab_sample;

    alter table lab_shift_routine 
       add constraint FK1ptnwbotcjmpswek29kv8f79q 
       foreign key (substance_id) 
       references lab_substance;

    alter table lab_shift_routine_param 
       add constraint FKmngrvimje1inboub0rr1npyee 
       foreign key (parameter_id) 
       references lab_parameter;

    alter table lab_shift_routine_param 
       add constraint FK4dc88a7e6lt4jk8swttlevv6o 
       foreign key (shift_routine_id) 
       references lab_shift_routine;

    alter table lab_sub_unit 
       add constraint FKsaq45yx5ud3cph1l20ejt49ne 
       foreign key (unit_id) 
       references lab_unit;

    alter table lab_substance 
       add constraint FKnrjlbmle9mbtj5o1o2liy1o91 
       foreign key (detail_area_id) 
       references lab_detail_area;

    alter table lab_substance 
       add constraint FKbkj0rl06gu4bwlu0fyqeu5v8c 
       foreign key (sample_type_id) 
       references lab_sample_type;

    alter table lab_substance 
       add constraint FK5b77arq8e9oqcq99xp6b3rqb 
       foreign key (sub_unit_id) 
       references lab_sub_unit;

    alter table lab_substance 
       add constraint FK8mxgtdrbtux5k04f4opwktv4s 
       foreign key (unit_id) 
       references lab_unit;

    alter table lab_unit 
       add constraint FKtikctdhe9j3g6udooi6dmufdh 
       foreign key (detail_area_id) 
       references lab_detail_area;

    alter table lhu_details 
       add constraint FK7d78nvj2inr0bkcfdrmx93e7j 
       foreign key (lhu_form_id) 
       references lhu_forms;

    alter table lhu_forms 
       add constraint FKem4avtqy1qp7u5ig7ghe9udws 
       foreign key (analyst_id) 
       references users;

    alter table lhu_forms 
       add constraint FKhq3hv5a3pn1e2f5lyaifclms8 
       foreign key (approver_id) 
       references users;

    alter table lhu_forms 
       add constraint FKa7rrcj0khhay9gddcd0erss8e 
       foreign key (reviewer_id) 
       references users;

    alter table maintenance_logs 
       add constraint FKiavahj8j2cxnivgecv98h9fq2 
       foreign key (equipment_id) 
       references equipment;

    alter table maintenance_logs 
       add constraint FKk8raose92jyqto2thal3wt8qi 
       foreign key (performed_by) 
       references users;

    alter table procedures 
       add constraint FKe295whppe2td19b8mcdyvsx4w 
       foreign key (created_by) 
       references users;

    alter table rls_parameters 
       add constraint FKhmb10g21tcjq5fh08n350hary 
       foreign key (rls_request_id) 
       references rls_requests;

    alter table rls_requests 
       add constraint FKoo87lhicm2vxoi9j21taqjuta 
       foreign key (analyst_id) 
       references users;

    alter table rls_requests 
       add constraint FK27koos2scccytsdm7todevmnb 
       foreign key (lab_approver_id) 
       references users;

    alter table rls_requests 
       add constraint FKqfihp2b61kdv8w66nwrfygfy6 
       foreign key (manager_approver_id) 
       references users;

    alter table rls_requests 
       add constraint FKpmi0m7uaj8rhx1ep9xildcgs1 
       foreign key (validator_id) 
       references users;

    alter table rls_requests 
       add constraint FKbn6levy9scj4j7dev9k6orcu4 
       foreign key (verifier_id) 
       references users;

    alter table stock_transactions 
       add constraint FK7fugsbc704m7063vy0q3851ma 
       foreign key (item_id) 
       references items;

    alter table stock_transactions 
       add constraint FKfglcxmctv9rlt6avq6pvfrn3e 
       foreign key (supplier_id) 
       references suppliers;

    alter table stock_transactions 
       add constraint FK22636p8lnuf1dl7tvet5dnjfs 
       foreign key (user_id) 
       references users;

    alter table user_roles 
       add constraint FKh8ciramu9cc9q3qcqiv4ue8a6 
       foreign key (role_id) 
       references roles;

    alter table user_roles 
       add constraint FKhfh9dx7w3ubf1co1vdev94g3f 
       foreign key (user_id) 
       references users;
