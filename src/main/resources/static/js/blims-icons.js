/* LabCore icon set - replaces legacy icon-font ligature spans with inline stroke SVGs. */
(function () {
    'use strict';

    var I = {
        expand_more: '<path d="m6 9 6 6 6-6"/>',
        chevron_left: '<path d="m15 18-6-6 6-6"/>',
        today: '<rect x="3" y="4" width="18" height="17" rx="2"/><path d="M8 2v4M16 2v4M3 10h18"/><rect x="7" y="13" width="5" height="4" rx="1"/>',
        /* 2026-07-22: nama ikon yang dipakai template tetapi belum punya gambar */
        calendar_month: '<rect x="3" y="4" width="18" height="17" rx="2"/><path d="M8 2v4M16 2v4M3 10h18"/><path d="M8 14h.01M12 14h.01M16 14h.01M8 18h.01M12 18h.01"/>',
        event: '<rect x="3" y="4" width="18" height="17" rx="2"/><path d="M8 2v4M16 2v4M3 10h18"/><circle cx="12" cy="15.5" r="1.6"/>',
        event_available: '<rect x="3" y="4" width="18" height="17" rx="2"/><path d="M8 2v4M16 2v4M3 10h18"/><path d="m8.5 15.5 2.2 2.2 4.3-4.3"/>',
        event_note: '<rect x="3" y="4" width="18" height="17" rx="2"/><path d="M8 2v4M16 2v4M3 10h18"/><path d="M7 14h10M7 17.5h6"/>',
        school: '<path d="m2 8.5 10-4.5 10 4.5-10 4.5z"/><path d="M6 10.8V16c0 1.5 2.7 3 6 3s6-1.5 6-3v-5.2"/><path d="M22 8.5V14"/>',
        badge: '<rect x="3" y="6" width="18" height="15" rx="2"/><path d="M9 6V4a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2v2"/><circle cx="12" cy="12.5" r="2.2"/><path d="M8.5 18.5c.7-1.5 2-2.2 3.5-2.2s2.8.7 3.5 2.2"/>',
        workspace_premium: '<circle cx="12" cy="9" r="6"/><path d="m9 14.5-1.5 7L12 19l4.5 2.5-1.5-7"/>',
        notifications: '<path d="M18 9a6 6 0 1 0-12 0c0 5-2 6.5-2 6.5h16S18 14 18 9"/><path d="M13.7 20a2 2 0 0 1-3.4 0"/>',
        notifications_none: '<path d="M18 9a6 6 0 1 0-12 0c0 5-2 6.5-2 6.5h16S18 14 18 9"/><path d="M13.7 20a2 2 0 0 1-3.4 0"/>',
        notifications_off: '<path d="M8.7 4.7A6 6 0 0 1 18 9c0 2.2.4 3.8.9 4.9"/><path d="M6.2 6.2A6 6 0 0 0 6 9c0 5-2 6.5-2 6.5h13"/><path d="M13.7 20a2 2 0 0 1-3.4 0"/><path d="m3 3 18 18"/>',
        info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5M12 8h.01"/>',
        error_outline: '<circle cx="12" cy="12" r="9"/><path d="M12 7v6M12 16h.01"/>',
        warning: '<path d="M10.3 3.9 2.6 17a2 2 0 0 0 1.7 3h15.4a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0"/><path d="M12 9v4M12 17h.01"/>',
        check_circle: '<circle cx="12" cy="12" r="9"/><path d="m8.5 12.3 2.3 2.3 4.7-4.7"/>',
        task_alt: '<path d="M21 12a9 9 0 1 1-4.2-7.6"/><path d="m8.5 12.3 2.3 2.3L21 5"/>',
        cancel: '<circle cx="12" cy="12" r="9"/><path d="m9 9 6 6M15 9l-6 6"/>',
        lock: '<rect x="4" y="10" width="16" height="11" rx="2"/><path d="M8 10V7a4 4 0 0 1 8 0v3"/>',
        verified: '<path d="m12 2 2.3 2 3-.3.6 3 2.6 1.6-1.4 2.7 1.4 2.7-2.6 1.6-.6 3-3-.3L12 20l-2.3-2-3 .3-.6-3L3.5 13.7 4.9 11 3.5 8.3l2.6-1.6.6-3 3 .3z"/><path d="m9 12 2 2 4-4"/>',
        save: '<path d="M19 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11l5 5v11a2 2 0 0 1-2 2"/><path d="M17 21v-8H7v8M7 3v5h8"/>',
        refresh: '<path d="M21 12a9 9 0 1 1-2.6-6.4"/><path d="M21 4v5h-5"/>',
        undo: '<path d="M3 8h11a6 6 0 0 1 0 12h-5"/><path d="m7 4-4 4 4 4"/>',
        send: '<path d="M22 2 11 13"/><path d="m22 2-7 20-4-9-9-4z"/>',
        menu: '<path d="M3 6h18M3 12h18M3 18h18"/>',
        notes: '<path d="M4 6h16M4 11h16M4 16h10"/>',
        flag: '<path d="M4 21V4"/><path d="M4 4h13l-2 4 2 4H4"/>',
        map: '<path d="m9 4-6 3v13l6-3 6 3 6-3V4l-6 3z"/><path d="M9 4v13M15 7v13"/>',
        tag: '<path d="M4 9h16M4 15h16M10 3 8 21M16 3l-2 18"/>',
        store: '<path d="M4 10v9a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-9"/><path d="M3 6.5 4.5 3h15L21 6.5a3 3 0 0 1-6 0 3 3 0 0 1-6 0 3 3 0 0 1-6 0"/>',
        grid_view: '<rect x="3" y="3" width="7.5" height="7.5" rx="1.5"/><rect x="13.5" y="3" width="7.5" height="7.5" rx="1.5"/><rect x="3" y="13.5" width="7.5" height="7.5" rx="1.5"/><rect x="13.5" y="13.5" width="7.5" height="7.5" rx="1.5"/>',
        widgets: '<rect x="3" y="3" width="7.5" height="7.5" rx="1.5"/><rect x="13.5" y="3" width="7.5" height="7.5" rx="1.5"/><rect x="3" y="13.5" width="7.5" height="7.5" rx="1.5"/><path d="m17.2 13.6 3.6 3.6-3.6 3.6-3.6-3.6z"/>',
        dashboard_customize: '<rect x="3" y="3" width="7.5" height="7.5" rx="1.5"/><rect x="3" y="13.5" width="7.5" height="7.5" rx="1.5"/><rect x="13.5" y="13.5" width="7.5" height="7.5" rx="1.5"/><path d="M17.2 3v7.5M13.5 6.7H21"/>',
        drag_indicator: '<circle cx="9" cy="6" r="1.3"/><circle cx="15" cy="6" r="1.3"/><circle cx="9" cy="12" r="1.3"/><circle cx="15" cy="12" r="1.3"/><circle cx="9" cy="18" r="1.3"/><circle cx="15" cy="18" r="1.3"/>',
        person_add: '<circle cx="9.5" cy="8" r="3.6"/><path d="M3 20c0-3.3 2.9-5.6 6.5-5.6s6.5 2.3 6.5 5.6"/><path d="M18.5 8.5v6M15.5 11.5h6"/>',
        how_to_reg: '<circle cx="9.5" cy="8" r="3.6"/><path d="M3 20c0-3.3 2.9-5.6 6.5-5.6 1.2 0 2.3.2 3.2.7"/><path d="m14.5 17.5 2.2 2.2 4.3-4.3"/>',
        assignment_ind: '<rect x="4" y="4" width="16" height="17" rx="2"/><path d="M9 4V3h6v1"/><circle cx="12" cy="11" r="2.2"/><path d="M8.5 17.5c.7-1.5 2-2.2 3.5-2.2s2.8.7 3.5 2.2"/>',
        contacts: '<rect x="3" y="5" width="18" height="14" rx="2"/><circle cx="9" cy="11" r="2.2"/><path d="M5.5 16.5c.6-1.4 1.9-2.1 3.5-2.1s2.9.7 3.5 2.1"/><path d="M15.5 10h3.5M15.5 13.5h3.5"/>',
        forum: '<path d="M4 4h12a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H8l-4 3z"/><path d="M8 16v1a2 2 0 0 0 2 2h6l4 3v-8a2 2 0 0 0-2-2h-1"/>',
        chat: '<path d="M21 12a8 8 0 0 1-8 8H4l-1 3V12a8 8 0 0 1 8-8h2a8 8 0 0 1 8 8"/>',
        rate_review: '<path d="M21 5v10a2 2 0 0 1-2 2H8l-4 3V5a2 2 0 0 1 2-2h13a2 2 0 0 1 2 2"/><path d="m14.5 6.5 2.5 2.5-4.5 4.5H10v-2.5z"/>',
        grading: '<rect x="4" y="3" width="16" height="12" rx="2"/><path d="M7.5 7h9M7.5 10.5h5"/><path d="m6 19.5 2.2 2.2 4.3-4.3"/>',
        playlist_add: '<path d="M4 6h11M4 11h11M4 16h6"/><path d="M18 12v8M14 16h8"/>',
        upload_file: '<path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z"/><path d="M14 3v5h5"/><path d="M12 18v-6M9.5 14.5 12 12l2.5 2.5"/>',
        picture_as_pdf: '<path d="M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z"/><path d="M14 3v5h5"/><path d="M8.5 17.5v-4M8.5 13.5h1.2a1.1 1.1 0 0 1 0 2.2H8.5M12.5 17.5v-4h1a1.6 1.6 0 0 1 0 4zM18.5 13.5h-1.6v4M17 15.6h1.2"/>',
        open_in_new: '<path d="M14 3h7v7"/><path d="M21 3 11 13"/><path d="M19 14v5a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2h5"/>',
        topic: '<path d="M3 7a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><path d="M8 13h8"/>',
        search_off: '<path d="M18 11a7 7 0 0 0-9.8-6.4"/><path d="M4.6 8.2A7 7 0 0 0 14.5 17.7"/><path d="m21 21-4.3-4.3"/><path d="m3 3 18 18"/>',
        travel_explore: '<circle cx="11" cy="11" r="8"/><path d="M3 11h16M11 3c2.2 2.4 3.3 5.1 3.3 8s-1.1 5.6-3.3 8c-2.2-2.4-3.3-5.1-3.3-8S8.8 5.4 11 3"/><path d="m21 21-3.5-3.5"/>',
        timeline: '<path d="m3 16 5-5 4 4 5-6 4 4"/><circle cx="8" cy="11" r="1.6"/><circle cx="12" cy="15" r="1.6"/><circle cx="17" cy="9" r="1.6"/>',
        /* Ikon "progres sample" (client 26 Agu: yang lama "jelek sekali").
           Yang lama memakai `timeline` -- garis zig-zag naik-turun dengan tiga
           titik, yaitu gambar GRAFIK TREN. Sample tidak naik-turun; ia berjalan
           lurus melewati tahap-tahap yang berurutan. Jadi digambar sebagai rel
           mendatar dengan tiga perhentian: dua yang sudah dilewati terisi
           penuh, satu yang sedang berjalan masih lingkaran kosong. */
        progres_sample: '<path d="M4 12h16"/><circle cx="5" cy="12" r="2.2" fill="currentColor" stroke="none"/><circle cx="12" cy="12" r="2.2" fill="currentColor" stroke="none"/><circle cx="19" cy="12" r="2.4"/>',
        insights: '<path d="M3 20h18"/><path d="m5 15 4-5 4 3 5-7"/><circle cx="18" cy="6" r="1.8"/>',
        analytics: '<rect x="3" y="3" width="18" height="18" rx="2"/><path d="M8 17v-4M12 17V8M16 17v-6"/>',
        add_chart: '<path d="M3 21V5"/><path d="M3 21h16"/><path d="M8 17v-6M13 17v-9"/><path d="M18 4v7M14.5 7.5h7"/>',
        hourglass_top: '<path d="M6 2h12M6 22h12"/><path d="M6 2c0 4.5 6 5.5 6 10 0-4.5 6-5.5 6-10"/><path d="M6 22c0-4.5 6-5.5 6-10 0 4.5 6 5.5 6 10"/>',
        build_circle: '<circle cx="12" cy="12" r="9"/><path d="M15.5 8.8a2.6 2.6 0 0 1-3.4 3.4l-3 3a1.4 1.4 0 0 1-2-2l3-3a2.6 2.6 0 0 1 3.4-3.4l-1.6 1.6 1.4 1.4z"/>',
        construction: '<path d="M3 21h18"/><path d="m6 17 6-9 6 9"/><path d="M9.5 12.5h5"/><path d="M12 3v3"/>',
        opacity: '<path d="M12 3s6 6.2 6 10a6 6 0 0 1-12 0c0-3.8 6-10 6-10"/><path d="M12 3v18"/>',
        home: '<path d="M3 10l9-7 9 7v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><path d="M9 22V12h6v10"/>',
        add: '<path d="M12 5v14M5 12h14"/>',
        add_circle: '<circle cx="12" cy="12" r="9"/><path d="M12 8v8M8 12h8"/>',
        close: '<path d="M18 6 6 18M6 6l12 12"/>',
        check: '<path d="M20 6 9 17l-5-5"/>',
        search: '<circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3"/>',
        delete: '<path d="M3 6h18"/><path d="M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6"/><path d="M10 11v6M14 11v6"/>',
        edit: '<path d="M17 3a2.8 2.8 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"/>',
        edit_note: '<path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 1 1 3 3L7 19l-4 1 1-4Z"/>',
        edit_square: '<path d="M12 3H5a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.4 2.6a2.1 2.1 0 1 1 3 3L12 15l-4 1 1-4Z"/>',
        visibility: '<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z"/><circle cx="12" cy="12" r="3"/>',
        description: '<path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8Z"/><path d="M14 2v6h6"/><path d="M9 13h6M9 17h6"/>',
        restore_from_trash: '<rect x="3" y="3" width="18" height="4" rx="1"/><path d="M5 7v13a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V7"/><path d="m9.5 14 2.5-2.5L14.5 14"/><path d="M12 11.5V18"/>',
        folder_open: '<path d="M2 8V5a2 2 0 0 1 2-2h4l2 3h9a2 2 0 0 1 2 2v1"/><path d="M3.7 10h17.4a1 1 0 0 1 1 1.2l-1.5 8a1 1 0 0 1-1 .8H4.2a1 1 0 0 1-1-.8l-.5-8a1 1 0 0 1 1-1.2Z"/>',
        approval: '<path d="M5 21h14"/><path d="M14 13V8.5C14 7 15 7 15 5a3 3 0 0 0-6 0c0 2 1 2 1 3.5V13"/><path d="M6.5 13h11A2.5 2.5 0 0 1 20 15.5V17H4v-1.5A2.5 2.5 0 0 1 6.5 13Z"/>',
        manage_accounts: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 21a6.5 6.5 0 0 1 9.4-5.8"/><circle cx="17.5" cy="17.5" r="2.2"/><path d="M17.5 13.8v1.2M17.5 20v1.2M21.2 17.5H20M15 17.5h-1.2M20.1 14.9l-.9.9M15.8 19.2l-.9.9M20.1 20.1l-.9-.9M15.8 15.8l-.9-.9"/>',
        inventory_2: '<path d="M21 8 12 3 3 8v8l9 5 9-5Z"/><path d="M3 8l9 5 9-5"/><path d="M12 13v8"/><path d="m7.5 5.5 9 5"/>',
        science: '<path d="M10 2v6.3L4.5 18a2 2 0 0 0 1.8 3h11.4a2 2 0 0 0 1.8-3L14 8.3V2"/><path d="M8.5 2h7"/><path d="M6.8 14h10.4"/>',
        list_alt: '<rect x="4" y="3" width="16" height="18" rx="2"/><path d="M9 8h7M9 12h7M9 16h4"/>',
        show_chart: '<path d="m3 17 6-6 4 4 8-8"/><path d="M15 7h6v6"/>',
        print: '<path d="M6 9V3h12v6"/><rect x="3" y="9" width="18" height="8" rx="2"/><path d="M6 14h12v7H6z"/>',
        mail: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="m3 7 9 6 9-6"/>',
        table_chart: '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M3 10h18M9 10v10"/>',
        table_view: '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M3 10h18M9 10v10M15 10v10"/>',
        grid_on: '<rect x="3" y="3" width="18" height="18" rx="2"/><path d="M3 9h18M3 15h18M9 3v18M15 3v18"/>',
        apps: '<rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/>',
        sync: '<path d="M3 12a9 9 0 0 1 15-6.7L21 8"/><path d="M21 3v5h-5"/><path d="M21 12a9 9 0 0 1-15 6.7L3 16"/><path d="M3 21v-5h5"/>',
        sync_alt: '<path d="M8 3 4 7l4 4"/><path d="M4 7h16"/><path d="m16 21 4-4-4-4"/><path d="M20 17H4"/>',
        replay: '<path d="M3 12a9 9 0 1 0 2.6-6.4L3 8"/><path d="M3 3v5h5"/>',
        play_circle: '<circle cx="12" cy="12" r="9"/><path d="M10 8.5v7l6-3.5Z"/>',
        person: '<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
        account_circle: '<circle cx="12" cy="12" r="9"/><circle cx="12" cy="10" r="3"/><path d="M6.2 18.5a7 7 0 0 1 11.6 0"/>',
        groups: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20a6.5 6.5 0 0 1 13 0"/><path d="M16 4.6a3.5 3.5 0 0 1 0 6.8"/><path d="M17.5 14.4a6.5 6.5 0 0 1 4 5.6"/>',
        cleaning_services: '<path d="M4.5 3h15"/><path d="M6 3v16a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V3"/><path d="M6 14h12"/>',
        arrow_drop_down: '<path d="m6 9 6 6 6-6"/>',
        chevron_right: '<path d="m9 6 6 6-6 6"/>',
        account_tree: '<rect x="9" y="2.5" width="6" height="5" rx="1"/><rect x="2.5" y="16.5" width="6" height="5" rx="1"/><rect x="15.5" y="16.5" width="6" height="5" rx="1"/><path d="M12 7.5V12M5.5 16.5V12h13v4.5"/>',
        settings: '<path d="M3 6h6M15 6h6M3 12h10M19 12h2M3 18h4M13 18h8"/><circle cx="12" cy="6" r="2"/><circle cx="16" cy="12" r="2"/><circle cx="9" cy="18" r="2"/>',
        rule: '<path d="M13 6h8M13 12h8M13 18h8"/><path d="m3 6 1.5 1.5L8 4"/><path d="m3 12 1.5 1.5L8 10"/><path d="m3 18 1.5 1.5L8 16"/>',
        checklist: '<path d="M13 6h8M13 12h8M13 18h8"/><path d="m3 6 1.5 1.5L8 4"/><path d="m3 12 1.5 1.5L8 10"/><path d="m3 18 1.5 1.5L8 16"/>',
        logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5"/><path d="M21 12H9"/>',
        login: '<path d="M15 3h4a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-4"/><path d="m10 17 5-5-5-5"/><path d="M15 12H3"/>',
        language: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18"/><path d="M12 3a13.5 13.5 0 0 1 0 18 13.5 13.5 0 0 1 0-18Z"/>',
        history_edu: '<path d="M20.2 3.8a4.6 4.6 0 0 0-6.5 0L5 12.5V19h6.5l8.7-8.7a4.6 4.6 0 0 0 0-6.5Z"/><path d="M16 8 2 22"/><path d="M17.5 15H10"/>',
        extension: '<path d="M9 3H5v4H3a2 2 0 0 0 0 4h2v4h4v2a2 2 0 0 0 4 0v-2h4v-4h2a2 2 0 0 0 0-4h-2V3h-4v2a2 2 0 0 1-4 0Z"/>',
        download: '<path d="M12 3v12"/><path d="m7 10 5 5 5-5"/><path d="M4 21h16"/>',
        upload: '<path d="M12 21V9"/><path d="m7 14 5-5 5 5"/><path d="M4 3h16"/>',
        content_copy: '<rect x="9" y="9" width="12" height="12" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/>',
        build: '<path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"/>',
        biotech: '<path d="M6 18h8"/><path d="M3 22h18"/><path d="M14 22a7 7 0 1 0 0-14h-1"/><path d="M9 14h2"/><path d="M9 12a2 2 0 0 1-2-2V6h6v4a2 2 0 0 1-2 2Z"/><path d="M12 6V3a1 1 0 0 0-1-1H9a1 1 0 0 0-1 1v3"/>',
        pest_control: '<circle cx="12" cy="13" r="5"/><path d="M12 8V6"/><path d="m9 4 1.5 2M15 4l-1.5 2"/><path d="M4 13h3M17 13h3"/><path d="m5 8 3 2M19 8l-3 2"/><path d="m5 18 3-2M19 18l-3-2"/>',
        view_week: '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M9 4v16M15 4v16"/>',
        verified_user: '<path d="M12 22s8-3.5 8-10V5l-8-3-8 3v7c0 6.5 8 10 8 10Z"/><path d="m9 11.5 2 2 4-4"/>',
        sell: '<path d="M20.6 12.6 12.6 20.6a2 2 0 0 1-2.8 0L3 14V3h11l6.6 6.6a2 2 0 0 1 0 2.8Z"/><circle cx="7.5" cy="7.5" r="1.5"/>',
        schedule: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 3"/>',
        request_quote: '<rect x="2" y="6" width="20" height="12" rx="2"/><circle cx="12" cy="12" r="2.5"/><path d="M6 12h.01M18 12h.01"/>',
        receipt_long: '<path d="M4 3h16v18l-2.5-1.5L15 21l-3-1.5L9 21l-2.5-1.5L4 21Z"/><path d="M8 8h8M8 12h8M8 16h5"/>',
        military_tech: '<circle cx="12" cy="9" r="5"/><path d="m8.7 13.4-2 7.6 5.3-3 5.3 3-2-7.6"/>',
        menu_open: '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M9 4v16"/><path d="m13.5 10 2 2-2 2"/>',
        local_shipping: '<path d="M14 17H2V6h12v11Z"/><path d="M14 9h4l3.5 3.5V17H14"/><circle cx="6" cy="18.5" r="1.8"/><circle cx="17.5" cy="18.5" r="1.8"/>',
        key: '<circle cx="8" cy="16" r="4.5"/><path d="m11.2 12.8 8.3-8.3"/><path d="m17 7 2.5 2.5M14.5 9.5 17 12"/>',
        history: '<path d="M3 12a9 9 0 1 0 2.6-6.4L3 8"/><path d="M3 3v5h5"/><path d="M12 7v5l3.5 2"/>',
        help: '<circle cx="12" cy="12" r="9"/><path d="M9.3 9a2.8 2.8 0 0 1 5.4 1c0 1.8-2.7 2.2-2.7 4"/><path d="M12 17.5h.01"/>',
        contact_support: '<circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="3.5"/><path d="m5.7 5.7 3.8 3.8M14.5 14.5l3.8 3.8M18.3 5.7l-3.8 3.8M9.5 14.5l-3.8 3.8"/>',
        fact_check: '<path d="M9 4H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2h-2"/><rect x="9" y="2" width="6" height="4" rx="1"/><path d="m8.5 13.5 2 2 5-5"/>',
        assignment_turned_in: '<path d="M9 4H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2h-2"/><rect x="9" y="2" width="6" height="4" rx="1"/><path d="m8.5 13.5 2 2 5-5"/>',
        error: '<circle cx="12" cy="12" r="9"/><path d="M12 8v5"/><path d="M12 16.5h.01"/>',
        donut_large: '<path d="M21.2 15.9A10 10 0 1 1 8 2.8"/><path d="M22 12A10 10 0 0 0 12 2v10Z"/>',
        colorize: '<path d="m2 22 1-4 8.5-8.5 3 3L6 21l-4 1Z"/><path d="m11.5 7.5 2-2 4 4-2 2"/><path d="m14.5 4.5 2-2.5 5.5 5.5-2.5 2"/>',
        book: '<path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20V2H6.5A2.5 2.5 0 0 0 4 4.5Z"/><path d="M4 19.5A2.5 2.5 0 0 0 6.5 22H20v-5"/>',
        auto_stories: '<path d="M12 6.5C10.5 4.8 8.4 4 6 4H3v14h4c2 0 3.8.7 5 2 1.2-1.3 3-2 5-2h4V4h-3c-2.4 0-4.5.8-6 2.5Z"/><path d="M12 6.5V20"/>',
        block: '<circle cx="12" cy="12" r="9"/><path d="m5.6 5.6 12.8 12.8"/>',
        arrow_upward: '<path d="M12 20V4"/><path d="m5 11 7-7 7 7"/>',
        arrow_downward: '<path d="M12 4v16"/><path d="m5 13 7 7 7-7"/>',
        filter_alt: '<path d="M3 5h18l-7 8v5.5L10 21v-8Z"/>',

        /* 2026-07-29: nama ikon yang dipakai halaman Metode Uji, Standar Acuan,
           Validasi & Verifikasi, Estimasi Ketidakpastian, dan module Maintenance &
           Calibration. Tanpa entri di sini, ikonnya jatuh ke FALLBACK (bulatan
           bergaris) - itu yang bikin ikon tampak "rusak". */
        arrow_back: '<path d="M19 12H5"/><path d="m12 19-7-7 7-7"/>',
        assignment: '<path d="M9 4H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2h-2"/><rect x="9" y="2" width="6" height="4" rx="1"/><path d="M8.5 12h7M8.5 16h4.5"/>',
        assignment_late: '<path d="M9 4H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2h-2"/><rect x="9" y="2" width="6" height="4" rx="1"/><path d="M12 10v4"/><path d="M12 17.5h.01"/>',
        event_busy: '<rect x="3" y="4" width="18" height="17" rx="2"/><path d="M8 2v4M16 2v4M3 10h18"/><path d="m9.5 13.5 5 5M14.5 13.5l-5 5"/>',
        folder: '<path d="M3 7a2 2 0 0 1 2-2h4l2 2.5h8a2 2 0 0 1 2 2V18a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z"/>',
        handyman: '<path d="M17.5 3 21 6.5l-3 3L14.5 6z"/><path d="M14.5 7.5 4 18a2.1 2.1 0 0 0 3 3l10.5-10.5"/>',
        health_and_safety: '<path d="M12 3 4.5 5.5v6c0 4.2 3 7.7 7.5 9.5 4.5-1.8 7.5-5.3 7.5-9.5v-6z"/><path d="M12 8.5v6M9 11.5h6"/>',
        link: '<path d="M10 13a4 4 0 0 0 5.7 0l3-3A4 4 0 0 0 13 4.3l-1.5 1.5"/><path d="M14 11a4 4 0 0 0-5.7 0l-3 3A4 4 0 0 0 11 19.7l1.5-1.5"/>',
        list: '<path d="M8 6h13M8 12h13M8 18h13"/><path d="M3.5 6h.01M3.5 12h.01M3.5 18h.01"/>',
        menu_book: '<path d="M12 6.5C10.5 4.8 8.4 4 6 4H3v14h4c2 0 3.8.7 5 2 1.2-1.3 3-2 5-2h4V4h-3c-2.4 0-4.5.8-6 2.5Z"/><path d="M12 6.5V20"/><path d="M6 8h3M6 11.5h3M15 8h3M15 11.5h3"/>',
        precision_manufacturing: '<path d="M3 21h18"/><rect x="5" y="16" width="8" height="4" rx="1"/><path d="M9 16v-5l5.5-2.7"/><circle cx="9" cy="11" r="1.6"/><rect x="14" y="4" width="6" height="5" rx="1.5"/>',
        report_problem: '<path d="M10.3 3.9 2.6 17a2 2 0 0 0 1.7 3h15.4a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0"/><path d="M12 9v4M12 17h.01"/>',
        rule_folder: '<path d="M3 7a2 2 0 0 1 2-2h4l2 2.5h8a2 2 0 0 1 2 2V18a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2Z"/><path d="m6.5 13.5 1.6 1.6 2.9-3.1"/><path d="m14.5 12.5 3 3M17.5 12.5l-3 3"/>',
        sticky_note_2: '<path d="M4 5a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v9l-6 6H6a2 2 0 0 1-2-2z"/><path d="M20 14h-4a2 2 0 0 0-2 2v4"/><path d="M8 8h8M8 11.5h6"/>',
        straighten: '<rect x="2" y="8" width="20" height="8" rx="1.5"/><path d="M6 8v3M10 8v3M14 8v3M18 8v3"/>',

        /* 2026-08-04: dipakai module Library (pusat informasi B-LIMS). Ditambahkan
           karena aplikasi TIDAK memuat webfont Material Icons -- nama ikon yang
           tidak ada di sini akan tampil sebagai FALLBACK (lingkaran bergaris),
           bukan ikon yang dimaksud. */
        help_outline: '<circle cx="12" cy="12" r="9"/><path d="M9.6 9.4a2.5 2.5 0 0 1 4.8.6c0 1.7-2.4 2-2.4 3.6"/><path d="M12 17h.01"/>',
        shield: '<path d="M12 3 4.5 5.8v5.6c0 4.3 3.1 8 7.5 9.6 4.4-1.6 7.5-5.3 7.5-9.6V5.8z"/>',
        article: '<rect x="4" y="3" width="16" height="18" rx="2"/><path d="M8 8h8M8 12h8M8 16h5"/>',
        category: '<path d="m12 3 4.2 6.4H7.8z"/><rect x="3.6" y="13" width="7" height="7" rx="1.2"/><circle cx="17.2" cy="16.5" r="3.6"/>',
        eco: '<path d="M20 4.5c.4 9-4.2 14.5-10 14.5a5 5 0 0 1-5-5C5 7.8 11.5 4.2 20 4.5Z"/><path d="M4 20.5c1.8-5.6 5.6-8.8 10.5-10.8"/>',
        campaign: '<path d="M3 10.2v3.6a1 1 0 0 0 1 1h3l6 3.7V5.5L7 9.2H4a1 1 0 0 0-1 1Z"/><path d="M16.8 9.6a3.6 3.6 0 0 1 0 4.8"/><path d="M19.4 7a7.2 7.2 0 0 1 0 10"/>',
        support_agent: '<path d="M4.2 13v-1a7.8 7.8 0 0 1 15.6 0v1"/><rect x="2.2" y="12.6" width="4" height="6" rx="1.6"/><rect x="17.8" y="12.6" width="4" height="6" rx="1.6"/><path d="M19.8 18.6v.6a2.8 2.8 0 0 1-2.8 2.8h-2.6"/>',
        event_repeat: '<rect x="3" y="4" width="18" height="17" rx="2"/><path d="M8 2v4M16 2v4M3 10h18"/><path d="M14.6 15.6a2.8 2.8 0 1 1-.9-2.3"/><path d="M15 12.4v2.6h-2.6"/>',
        quiz: '<rect x="3" y="3" width="18" height="18" rx="2"/><path d="M9.6 9.2a2.4 2.4 0 0 1 4.8.4c0 1.6-2.4 1.9-2.4 3.4"/><path d="M12 16.6h.01"/>',

        /* 2026-08-21: delapan nama ini DIPAKAI template tetapi tidak ada di peta,
           jadi selama ini semuanya tergambar sebagai FALLBACK (lingkaran bergaris)
           dan terlihat seperti ikon rusak. Yang paling kentara arrow_forward --
           dipakai tombol "Lanjut ke ..." di workflowNav, jadi muncul di SETIAP
           halaman alur sample. Ketahuan dari audit nama ikon template lawan peta,
           bukan dari melihat halaman satu per satu. */
        arrow_forward: '<path d="M5 12h14"/><path d="m12 5 7 7-7 7"/>',
        done_all: '<path d="m2 12.5 4 4 8-8"/><path d="m10.5 15.5 1.5 1.5 9.5-9.5"/>',
        playlist_add_check: '<path d="M3 6h11"/><path d="M3 11h11"/><path d="M3 16h6"/><path d="m13.5 17.5 2.5 2.5 5-5"/>',
        gpp_maybe: '<path d="M12 3 4.5 5.8v5.6c0 4.3 3.1 8 7.5 9.6 4.4-1.6 7.5-5.3 7.5-9.6V5.8z"/><path d="M10.4 9.6a1.7 1.7 0 0 1 3.3.5c0 1.2-1.7 1.5-1.7 2.6"/><path d="M12 15.6h.01"/>',
        cloud_download: '<path d="M7.2 17.5a4.4 4.4 0 0 1-.4-8.8 5.9 5.9 0 0 1 11.3 1.6 3.8 3.8 0 0 1-.6 7.2"/><path d="M12 11v8"/><path d="m9 16 3 3 3-3"/>',
        pending_actions: '<path d="M9.5 4H6a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2h4.5"/><rect x="8" y="2" width="8" height="4" rx="1"/><circle cx="17.5" cy="16.5" r="4.5"/><path d="M17.5 14.4v2.3l1.6.9"/>',
        production_quantity_limits: '<circle cx="9" cy="20" r="1.4"/><circle cx="16.5" cy="20" r="1.4"/><path d="M2 3h2.3l2.2 12.2a1.6 1.6 0 0 0 1.6 1.3h8.6"/><path d="M6 6.5h8"/><path d="M19.5 3v5.5M19.5 11.4h.01"/>',
        swap_vert: '<path d="M7.5 20V4"/><path d="m4 7.5 3.5-3.5L11 7.5"/><path d="M16.5 4v16"/><path d="m13 16.5 3.5 3.5 3.5-3.5"/>',
        trending_down: '<path d="m3 7 6 6 4-4 8 8"/><path d="M21 12v5h-5"/>',
        /* 2026-08-26: tujuh nama yang dipakai template tetapi belum punya
           gambar, ketahuan waktu client bertanya kenapa kolom "Dipakai" di tabel
           komposisi gas tidak ada centangnya. Tombolnya ada dan bisa diklik;
           yang tidak ada gambarnya, jadi TERCENTANG dan TIDAK TERCENTANG
           tergambar sama persis sebagai FALLBACK (lingkaran bergaris). */
        check_box: '<rect x="3.5" y="3.5" width="17" height="17" rx="3"/><path d="m8 12.3 2.6 2.6L16.5 9"/>',
        check_box_outline_blank: '<rect x="3.5" y="3.5" width="17" height="17" rx="3"/>',
        radio_button_unchecked: '<circle cx="12" cy="12" r="8.5"/>',
        play_arrow: '<path d="M8 5.5v13l10-6.5z"/>',
        attach_file: '<path d="M20 11.5 12.4 19a4.6 4.6 0 0 1-6.5-6.5l7.8-7.8a3 3 0 0 1 4.3 4.3l-7.7 7.7a1.5 1.5 0 0 1-2.1-2.1l7-7"/>',
        layers: '<path d="m12 3 9 5-9 5-9-5z"/><path d="m3.5 12.5 8.5 4.7 8.5-4.7"/><path d="m3.5 16.5 8.5 4.7 8.5-4.7"/>',
        touch_app: '<path d="M10 10V6a2 2 0 1 1 4 0v7"/><path d="M14 11.5a2 2 0 0 1 4 0V16a5 5 0 0 1-5 5h-1.2a4 4 0 0 1-3-1.4l-3.2-3.8a1.8 1.8 0 0 1 2.6-2.4L10 15"/>'
    };

    var FALLBACK = '<circle cx="12" cy="12" r="9"/><path d="M8 12h8"/>';

    function swap(el) {
        if (el.dataset.xi) return;
        var name = (el.textContent || '').trim();
        if (!name) return;
        el.dataset.xi = name;
        el.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9"'
            + ' stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">'
            + (I[name] || FALLBACK) + '</svg>';
    }

    function run(root) {
        (root || document).querySelectorAll('.material-icons').forEach(swap);
    }

    /* API kecil untuk elemen yang DIBUAT SETELAH halaman selesai dimuat.
       Sebelum ini, run() hanya dipanggil sekali saat DOMContentLoaded, jadi ikon
       pada elemen yang disisipkan belakangan lewat innerHTML (mis. baris saran
       pencarian di Library) TIDAK PERNAH diganti SVG -- yang terlihat hanya kotak
       kosong. swap() sudah idempoten (dilewati kalau data-xi sudah ada), jadi
       memanggil ini berulang aman dan murah. */
    window.blimsIcons = { refresh: run };

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', function () { run(); });
    } else {
        run();
    }
    /* 15-10: setelah Save di Result Entry ikon sempat hilang semua. Jalankan lagi
       saat halaman selesai dimuat / ditampilkan ulang, dan untuk elemen yang
       disisipkan belakangan (MutationObserver), supaya tidak ada ikon yang tertinggal. */
    window.addEventListener('load', function () { run(); });
    window.addEventListener('pageshow', function () { run(); });
    if (window.MutationObserver) {
        var tunda = null;
        new MutationObserver(function () {
            if (tunda) return;
            tunda = setTimeout(function () { tunda = null; run(); }, 50);
        }).observe(document.documentElement, { childList: true, subtree: true });
    }
})();
