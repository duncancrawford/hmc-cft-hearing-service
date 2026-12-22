-- Invented data. HIDDEN marks a value that must never be returned.
insert into hearing (hearing_id, status, is_linked_flag) values (2000000001, 'LISTED', 'f');
insert into hearing (hearing_id, status, is_linked_flag) values (2000000002, 'CANCELLED', 'f');
insert into hearing (hearing_id, status, is_linked_flag) values (2000000003, 'COMPLETED', 'f');
insert into hearing (hearing_id, status, is_linked_flag) values (2000000004, 'LISTED', 'f');
insert into hearing (hearing_id, status, is_linked_flag) values (2000000005, 'LISTED', 'f');
insert into hearing (hearing_id, status, is_linked_flag) values (2000000006, 'LISTED', 'f');
insert into hearing (hearing_id, status, is_linked_flag) values (2000000007, 'HEARING_REQUESTED', 'f');
insert into hearing (hearing_id, status, is_linked_flag) values (2000000008, 'LISTED', 'f');
insert into hearing (hearing_id, status, is_linked_flag) values (2000000009, 'LISTED', 'f');

-- An earlier version of the first hearing's request, which had someone who was then removed.
insert into case_hearing_request (case_hearing_id, auto_list_flag, hearing_type, required_duration_in_minutes, hearing_priority_type, hmcts_service_code, case_reference, hearing_request_received_date_time, case_url_context_path, hmcts_internal_case_name, public_case_name, owning_location_id, case_restricted_flag, case_sla_start_date, hearing_request_version, hearing_id, listing_comments)
values (9000, 'f', 'hearingType1', 60, 'standard', 'TEST', '9999000000000012', '2021-08-10 11:20:00', 'https://cases.example.test/9999000000000012', 'HIDDEN internal case name', 'HIDDEN public case name', 'HIDDEN-loc', 'f', '2021-10-10 00:00:00', 1, 2000000001, 'HIDDEN listing comments');
insert into case_hearing_request (case_hearing_id, auto_list_flag, hearing_type, required_duration_in_minutes, hearing_priority_type, hmcts_service_code, case_reference, hearing_request_received_date_time, case_url_context_path, hmcts_internal_case_name, public_case_name, owning_location_id, case_restricted_flag, case_sla_start_date, hearing_request_version, hearing_id, listing_comments)
values (9001, 'f', 'hearingType1', 60, 'standard', 'TEST', '9999000000000012', '2021-08-10 11:20:00', 'https://cases.example.test/9999000000000012', 'HIDDEN internal case name', 'HIDDEN public case name', 'HIDDEN-loc', 'f', '2021-10-10 00:00:00', 2, 2000000001, 'HIDDEN listing comments');
insert into case_hearing_request (case_hearing_id, auto_list_flag, hearing_type, required_duration_in_minutes, hearing_priority_type, hmcts_service_code, case_reference, hearing_request_received_date_time, case_url_context_path, hmcts_internal_case_name, public_case_name, owning_location_id, case_restricted_flag, case_sla_start_date, hearing_request_version, hearing_id, listing_comments)
values (9002, 'f', 'hearingType1', 60, 'standard', 'TEST', '9999000000000012', '2021-08-10 11:20:00', 'https://cases.example.test/9999000000000012', 'HIDDEN internal case name', 'HIDDEN public case name', 'HIDDEN-loc', 'f', '2021-10-10 00:00:00', 2, 2000000002, 'HIDDEN listing comments');
insert into case_hearing_request (case_hearing_id, auto_list_flag, hearing_type, required_duration_in_minutes, hearing_priority_type, hmcts_service_code, case_reference, hearing_request_received_date_time, case_url_context_path, hmcts_internal_case_name, public_case_name, owning_location_id, case_restricted_flag, case_sla_start_date, hearing_request_version, hearing_id, listing_comments)
values (9003, 'f', 'hearingType1', 60, 'standard', 'TEST', '9999000000000012', '2021-08-10 11:20:00', 'https://cases.example.test/9999000000000012', 'HIDDEN internal case name', 'HIDDEN public case name', 'HIDDEN-loc', 'f', '2021-10-10 00:00:00', 2, 2000000003, 'HIDDEN listing comments');
insert into case_hearing_request (case_hearing_id, auto_list_flag, hearing_type, required_duration_in_minutes, hearing_priority_type, hmcts_service_code, case_reference, hearing_request_received_date_time, case_url_context_path, hmcts_internal_case_name, public_case_name, owning_location_id, case_restricted_flag, case_sla_start_date, hearing_request_version, hearing_id, listing_comments)
values (9004, 'f', 'hearingType1', 60, 'standard', 'TEST', '9999000000000012', '2021-08-10 11:20:00', 'https://cases.example.test/9999000000000012', 'HIDDEN internal case name', 'HIDDEN public case name', 'HIDDEN-loc', 'f', '2021-10-10 00:00:00', 2, 2000000004, 'HIDDEN listing comments');
insert into case_hearing_request (case_hearing_id, auto_list_flag, hearing_type, required_duration_in_minutes, hearing_priority_type, hmcts_service_code, case_reference, hearing_request_received_date_time, case_url_context_path, hmcts_internal_case_name, public_case_name, owning_location_id, case_restricted_flag, case_sla_start_date, hearing_request_version, hearing_id, listing_comments)
values (9005, 'f', 'hearingType1', 60, 'standard', 'TEST', '9999000000000012', '2021-08-10 11:20:00', 'https://cases.example.test/9999000000000012', 'HIDDEN internal case name', 'HIDDEN public case name', 'HIDDEN-loc', 'f', '2021-10-10 00:00:00', 2, 2000000005, 'HIDDEN listing comments');
insert into case_hearing_request (case_hearing_id, auto_list_flag, hearing_type, required_duration_in_minutes, hearing_priority_type, hmcts_service_code, case_reference, hearing_request_received_date_time, case_url_context_path, hmcts_internal_case_name, public_case_name, owning_location_id, case_restricted_flag, case_sla_start_date, hearing_request_version, hearing_id, listing_comments)
values (9006, 'f', 'hearingType1', 60, 'standard', 'TEST', '9999000000000020', '2021-08-10 11:20:00', 'https://cases.example.test/9999000000000020', 'HIDDEN internal case name', 'HIDDEN public case name', 'HIDDEN-loc', 'f', '2021-10-10 00:00:00', 2, 2000000006, 'HIDDEN listing comments');
insert into case_hearing_request (case_hearing_id, auto_list_flag, hearing_type, required_duration_in_minutes, hearing_priority_type, hmcts_service_code, case_reference, hearing_request_received_date_time, case_url_context_path, hmcts_internal_case_name, public_case_name, owning_location_id, case_restricted_flag, case_sla_start_date, hearing_request_version, hearing_id, listing_comments)
values (9007, 'f', 'hearingType1', 60, 'standard', 'TEST', '9999000000000020', '2021-08-10 11:20:00', 'https://cases.example.test/9999000000000020', 'HIDDEN internal case name', 'HIDDEN public case name', 'HIDDEN-loc', 't', '2021-10-10 00:00:00', 2, 2000000007, 'HIDDEN listing comments');
insert into case_hearing_request (case_hearing_id, auto_list_flag, hearing_type, required_duration_in_minutes, hearing_priority_type, hmcts_service_code, case_reference, hearing_request_received_date_time, case_url_context_path, hmcts_internal_case_name, public_case_name, owning_location_id, case_restricted_flag, case_sla_start_date, hearing_request_version, hearing_id, listing_comments)
values (9008, 'f', 'hearingType1', 60, 'standard', 'TEST', '9999000000000046', '2021-08-10 11:20:00', 'https://cases.example.test/9999000000000046', 'HIDDEN internal case name', 'HIDDEN public case name', 'HIDDEN-loc', 'f', '2021-10-10 00:00:00', 2, 2000000008, 'HIDDEN listing comments');
insert into case_hearing_request (case_hearing_id, auto_list_flag, hearing_type, required_duration_in_minutes, hearing_priority_type, hmcts_service_code, case_reference, hearing_request_received_date_time, case_url_context_path, hmcts_internal_case_name, public_case_name, owning_location_id, case_restricted_flag, case_sla_start_date, hearing_request_version, hearing_id, listing_comments)
values (9009, 'f', 'hearingType1', 60, 'standard', 'TEST', '9999000000000046', '2021-08-10 11:20:00', 'https://cases.example.test/9999000000000046', 'HIDDEN internal case name', 'HIDDEN public case name', 'HIDDEN-loc', 'f', '2021-10-10 00:00:00', 2, 2000000009, 'HIDDEN listing comments');

insert into hearing_channels (hearing_channels_id, hearing_channel_type, case_hearing_id) values (9001, 'INTER', 9001);
insert into hearing_channels (hearing_channels_id, hearing_channel_type, case_hearing_id) values (9002, 'INTER', 9002);
insert into hearing_channels (hearing_channels_id, hearing_channel_type, case_hearing_id) values (9003, 'INTER', 9003);
insert into hearing_channels (hearing_channels_id, hearing_channel_type, case_hearing_id) values (9004, 'VID', 9004);
insert into hearing_channels (hearing_channels_id, hearing_channel_type, case_hearing_id) values (9005, 'INTER', 9005);
insert into hearing_channels (hearing_channels_id, hearing_channel_type, case_hearing_id) values (9006, 'INTER', 9006);
insert into hearing_channels (hearing_channels_id, hearing_channel_type, case_hearing_id) values (9007, 'INTER', 9007);
insert into hearing_channels (hearing_channels_id, hearing_channel_type, case_hearing_id) values (9008, 'INTER', 9008);
insert into hearing_channels (hearing_channels_id, hearing_channel_type, case_hearing_id) values (9009, 'INTER', 9009);

-- An earlier response to the first hearing, naming the person who was then removed.
insert into hearing_response (hearing_response_id, hearing_id, received_date_time, listing_status, listing_case_status, request_version) values (9000, 2000000001, '2021-08-09 11:20:00', 'FIXED', 'LISTED', 1);
insert into hearing_response (hearing_response_id, hearing_id, received_date_time, listing_status, listing_case_status, request_version) values (9001, 2000000001, '2021-08-10 11:20:00', 'FIXED', 'LISTED', 2);
insert into hearing_response (hearing_response_id, hearing_id, received_date_time, listing_status, listing_case_status, request_version) values (9002, 2000000002, '2021-08-10 11:20:00', 'FIXED', 'LISTED', 2);
insert into hearing_response (hearing_response_id, hearing_id, received_date_time, listing_status, listing_case_status, request_version) values (9003, 2000000003, '2021-08-10 11:20:00', 'FIXED', 'LISTED', 2);
insert into hearing_response (hearing_response_id, hearing_id, received_date_time, listing_status, listing_case_status, request_version) values (9004, 2000000004, '2021-08-10 11:20:00', 'FIXED', 'LISTED', 2);
insert into hearing_response (hearing_response_id, hearing_id, received_date_time, listing_status, listing_case_status, request_version) values (9005, 2000000005, '2021-08-10 11:20:00', 'FIXED', 'LISTED', 2);
insert into hearing_response (hearing_response_id, hearing_id, received_date_time, listing_status, listing_case_status, request_version) values (9006, 2000000006, '2021-08-10 11:20:00', 'FIXED', 'LISTED', 2);
insert into hearing_response (hearing_response_id, hearing_id, received_date_time, listing_status, listing_case_status, request_version) values (9007, 2000000007, '2021-08-10 11:20:00', 'FIXED', 'LISTED', 2);
-- 2000000008 is listed with no response. 2000000009's whole-hearing entry has no start.
insert into hearing_response (hearing_response_id, hearing_id, received_date_time, listing_status, listing_case_status, request_version) values (9009, 2000000009, '2021-08-10 11:20:00', 'FIXED', 'LISTED', 2);

insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9000, 9000, current_date + 7 + time '10:00', current_date + 7 + time '16:00', 'HIDDEN-venue', 'HIDDEN-room');
-- Stored before the hearing's earlier days.
insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9010, 9001, current_date + 9 + time '10:00', current_date + 9 + time '16:00', 'venue9010', 'HIDDEN-room');
insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9001, 9001, current_date - 7 + time '10:00', current_date - 7 + time '16:00', 'venue9001', 'HIDDEN-room');
insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9002, 9001, current_date + 7 + time '10:00', current_date + 7 + time '16:00', 'venue9002', 'HIDDEN-room');
insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9003, 9001, current_date + 8 + time '10:00', current_date + 8 + time '16:00', 'venue9003', 'HIDDEN-room');
-- The whole-hearing entry, which HMC always saves last.
insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9020, 9001, current_date - 7 + time '10:00', current_date + 9 + time '16:00', 'HIDDEN-venue', 'HIDDEN-room');
insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9004, 9002, current_date + 7 + time '10:00', current_date + 7 + time '16:00', 'venue9004', 'HIDDEN-room');
insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9005, 9003, current_date - 7 + time '10:00', current_date - 7 + time '16:00', 'venue9005', 'HIDDEN-room');
insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9006, 9004, current_date + 7 + time '10:00', current_date + 7 + time '16:00', 'venue9006', 'HIDDEN-room');
insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9007, 9005, current_date - 7 + time '10:00', current_date - 7 + time '16:00', 'venue9007', 'HIDDEN-room');
insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9008, 9006, current_date + 7 + time '10:00', current_date + 7 + time '16:00', 'venue9008', 'HIDDEN-room');
insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9009, 9007, current_date + 7 + time '10:00', current_date + 7 + time '16:00', 'venue9009', 'HIDDEN-room');
insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9021, 9009, null, null, 'HIDDEN-venue', 'HIDDEN-room');
insert into hearing_day_details (hearing_day_id, hearing_response_id, start_date_time, end_date_time, venue_id, room_id) values (9012, 9009, current_date + 7 + time '10:00', current_date + 7 + time '16:00', 'venue9012', 'HIDDEN-room');

insert into hearing_day_panel (id, hearing_day_id, panel_user_id, is_presiding) values (9001, 9001, 'HIDDEN-judge', 't');
insert into hearing_day_panel (id, hearing_day_id, panel_user_id, is_presiding) values (9002, 9002, 'HIDDEN-judge', 't');
insert into hearing_day_panel (id, hearing_day_id, panel_user_id, is_presiding) values (9003, 9003, 'HIDDEN-judge', 't');
insert into hearing_day_panel (id, hearing_day_id, panel_user_id, is_presiding) values (9004, 9004, 'HIDDEN-judge', 't');
insert into hearing_day_panel (id, hearing_day_id, panel_user_id, is_presiding) values (9005, 9005, 'HIDDEN-judge', 't');
insert into hearing_day_panel (id, hearing_day_id, panel_user_id, is_presiding) values (9006, 9006, 'HIDDEN-judge', 't');
insert into hearing_day_panel (id, hearing_day_id, panel_user_id, is_presiding) values (9007, 9007, 'HIDDEN-judge', 't');
insert into hearing_day_panel (id, hearing_day_id, panel_user_id, is_presiding) values (9008, 9008, 'HIDDEN-judge', 't');
insert into hearing_day_panel (id, hearing_day_id, panel_user_id, is_presiding) values (9009, 9009, 'HIDDEN-judge', 't');

insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9001, 9001, 'P1', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9002, 9002, 'P1', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9003, 9002, 'P2', 'VIDCVP');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9004, 9002, 'P3', null);
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9005, 9002, 'ORG1', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9006, 9003, 'P2', 'VIDCVP');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9007, 9004, 'P1', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9008, 9005, 'P1', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9009, 9006, 'P4', 'VIDCVP');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9010, 9007, 'P1', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9011, 9008, 'P5', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9012, 9009, 'P5', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9013, 9000, 'P0', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9014, 9010, 'P1', 'VIDCVP');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9015, 9010, 'P3', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9016, 9012, 'P6', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9017, 9020, 'P1', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9018, 9020, 'P2', 'VIDCVP');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9019, 9020, 'P3', null);
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9020, 9020, 'ORG1', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9021, 9021, 'P6', 'INTER');
insert into hearing_attendee_details (id, hearing_day_id, party_id, party_sub_channel_type) values (9022, 9021, 'P7', 'INTER');

-- P1 (due in person) and P4 (remote, on another hearing) share a name.
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9001, 9000, 'P0', 'IND', 'HIDDEN-role');
insert into individual_detail (id, tech_party_id, title, first_name, last_name, vulnerable_flag, vulnerability_details, other_reasonable_adjustment_details, custody_status, interpreter_language, channel_type) values (9001, 9001, 'HIDDEN-title', 'Removed', 'HIDDEN-person', 't', 'HIDDEN vulnerability', 'HIDDEN adjustment', 'HIDDEN custody', 'HIDDEN-lg', 'HIDDEN-ch');
insert into contact_details (id, tech_party_id, contact_type, contact_details) values (9001, 9001, 'email', 'HIDDEN@example.test');
insert into reasonable_adjustments (id, tech_party_id, reasonable_adjustment_code) values (9001, 9001, 'HIDDEN-ra');
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9002, 9001, 'P1', 'IND', 'APPL');
insert into individual_detail (id, tech_party_id, title, first_name, last_name, vulnerable_flag, vulnerability_details, other_reasonable_adjustment_details, custody_status, interpreter_language, channel_type) values (9002, 9002, 'HIDDEN-title', 'Zoë', 'Example-One', 't', 'HIDDEN vulnerability', 'HIDDEN adjustment', 'HIDDEN custody', 'HIDDEN-lg', 'HIDDEN-ch');
insert into contact_details (id, tech_party_id, contact_type, contact_details) values (9002, 9002, 'email', 'HIDDEN@example.test');
insert into reasonable_adjustments (id, tech_party_id, reasonable_adjustment_code) values (9002, 9002, 'HIDDEN-ra');
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9003, 9001, 'P2', 'IND', 'HIDDEN-role');
insert into individual_detail (id, tech_party_id, title, first_name, last_name, vulnerable_flag, vulnerability_details, other_reasonable_adjustment_details, custody_status, interpreter_language, channel_type) values (9003, 9003, 'HIDDEN-title', 'HIDDEN-remote', 'Two', 't', 'HIDDEN vulnerability', 'HIDDEN adjustment', 'HIDDEN custody', 'HIDDEN-lg', 'HIDDEN-ch');
insert into contact_details (id, tech_party_id, contact_type, contact_details) values (9003, 9003, 'email', 'HIDDEN@example.test');
insert into reasonable_adjustments (id, tech_party_id, reasonable_adjustment_code) values (9003, 9003, 'HIDDEN-ra');
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9004, 9001, 'P3', 'IND', 'WITN');
insert into individual_detail (id, tech_party_id, title, first_name, last_name, vulnerable_flag, vulnerability_details, other_reasonable_adjustment_details, custody_status, interpreter_language, channel_type) values (9004, 9004, 'HIDDEN-title', 'Ada', 'Three', 't', 'HIDDEN vulnerability', 'HIDDEN adjustment', 'HIDDEN custody', 'HIDDEN-lg', 'HIDDEN-ch');
insert into contact_details (id, tech_party_id, contact_type, contact_details) values (9004, 9004, 'email', 'HIDDEN@example.test');
insert into reasonable_adjustments (id, tech_party_id, reasonable_adjustment_code) values (9004, 9004, 'HIDDEN-ra');
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9005, 9001, 'ORG1', 'ORG', 'LEGAL');
insert into organisation_detail (id, tech_party_id, organisation_name, organisation_type_code, hmcts_organisation_reference) values (9005, 9005, 'Example Organisation', 'HIDDEN-type', 'HIDDEN-org-ref');
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9006, 9002, 'P1', 'IND', 'HIDDEN-role');
insert into individual_detail (id, tech_party_id, title, first_name, last_name, vulnerable_flag, vulnerability_details, other_reasonable_adjustment_details, custody_status, interpreter_language, channel_type) values (9006, 9006, 'HIDDEN-title', 'Zoë', 'Example-One', 't', 'HIDDEN vulnerability', 'HIDDEN adjustment', 'HIDDEN custody', 'HIDDEN-lg', 'HIDDEN-ch');
insert into contact_details (id, tech_party_id, contact_type, contact_details) values (9006, 9006, 'email', 'HIDDEN@example.test');
insert into reasonable_adjustments (id, tech_party_id, reasonable_adjustment_code) values (9006, 9006, 'HIDDEN-ra');
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9007, 9003, 'P1', 'IND', 'HIDDEN-role');
insert into individual_detail (id, tech_party_id, title, first_name, last_name, vulnerable_flag, vulnerability_details, other_reasonable_adjustment_details, custody_status, interpreter_language, channel_type) values (9007, 9007, 'HIDDEN-title', 'Zoë', 'Example-One', 't', 'HIDDEN vulnerability', 'HIDDEN adjustment', 'HIDDEN custody', 'HIDDEN-lg', 'HIDDEN-ch');
insert into contact_details (id, tech_party_id, contact_type, contact_details) values (9007, 9007, 'email', 'HIDDEN@example.test');
insert into reasonable_adjustments (id, tech_party_id, reasonable_adjustment_code) values (9007, 9007, 'HIDDEN-ra');
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9008, 9004, 'P4', 'IND', 'HIDDEN-role');
insert into individual_detail (id, tech_party_id, title, first_name, last_name, vulnerable_flag, vulnerability_details, other_reasonable_adjustment_details, custody_status, interpreter_language, channel_type) values (9008, 9008, 'HIDDEN-title', 'ZOE', 'Example-One', 't', 'HIDDEN vulnerability', 'HIDDEN adjustment', 'HIDDEN custody', 'HIDDEN-lg', 'HIDDEN-ch');
insert into contact_details (id, tech_party_id, contact_type, contact_details) values (9008, 9008, 'email', 'HIDDEN@example.test');
insert into reasonable_adjustments (id, tech_party_id, reasonable_adjustment_code) values (9008, 9008, 'HIDDEN-ra');
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9009, 9005, 'P1', 'IND', 'HIDDEN-role');
insert into individual_detail (id, tech_party_id, title, first_name, last_name, vulnerable_flag, vulnerability_details, other_reasonable_adjustment_details, custody_status, interpreter_language, channel_type) values (9009, 9009, 'HIDDEN-title', 'Zoë', 'Example-One', 't', 'HIDDEN vulnerability', 'HIDDEN adjustment', 'HIDDEN custody', 'HIDDEN-lg', 'HIDDEN-ch');
insert into contact_details (id, tech_party_id, contact_type, contact_details) values (9009, 9009, 'email', 'HIDDEN@example.test');
insert into reasonable_adjustments (id, tech_party_id, reasonable_adjustment_code) values (9009, 9009, 'HIDDEN-ra');
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9010, 9006, 'P5', 'IND', 'RESP');
insert into individual_detail (id, tech_party_id, title, first_name, last_name, vulnerable_flag, vulnerability_details, other_reasonable_adjustment_details, custody_status, interpreter_language, channel_type) values (9010, 9010, 'HIDDEN-title', 'Bea', 'Five', 't', 'HIDDEN vulnerability', 'HIDDEN adjustment', 'HIDDEN custody', 'HIDDEN-lg', 'HIDDEN-ch');
insert into contact_details (id, tech_party_id, contact_type, contact_details) values (9010, 9010, 'email', 'HIDDEN@example.test');
insert into reasonable_adjustments (id, tech_party_id, reasonable_adjustment_code) values (9010, 9010, 'HIDDEN-ra');
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9011, 9007, 'P5', 'IND', 'RESP');
insert into individual_detail (id, tech_party_id, title, first_name, last_name, vulnerable_flag, vulnerability_details, other_reasonable_adjustment_details, custody_status, interpreter_language, channel_type) values (9011, 9011, 'HIDDEN-title', 'Bea', 'Five', 't', 'HIDDEN vulnerability', 'HIDDEN adjustment', 'HIDDEN custody', 'HIDDEN-lg', 'HIDDEN-ch');
insert into contact_details (id, tech_party_id, contact_type, contact_details) values (9011, 9011, 'email', 'HIDDEN@example.test');
insert into reasonable_adjustments (id, tech_party_id, reasonable_adjustment_code) values (9011, 9011, 'HIDDEN-ra');
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9012, 9009, 'P6', 'IND', 'APPL');
insert into individual_detail (id, tech_party_id, title, first_name, last_name) values (9012, 9012, 'HIDDEN-title', 'Cara', 'Six');
-- For listings saved through HMC's own code.
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9013, 9008, 'P10', 'IND', 'APPL');
insert into individual_detail (id, tech_party_id, title, first_name, last_name) values (9013, 9013, 'HIDDEN-title', 'Dan', 'Listed');
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9014, 9008, 'P11', 'IND', 'APPL');
insert into individual_detail (id, tech_party_id, title, first_name, last_name) values (9014, 9014, 'HIDDEN-title', 'Eve', 'Listed');
insert into hearing_party (tech_party_id, case_hearing_id, party_reference, party_type, party_role_type) values (9015, 9008, 'P12', 'IND', 'APPL');
insert into individual_detail (id, tech_party_id, title, first_name, last_name) values (9015, 9015, 'HIDDEN-title', 'Fay', 'Listed');
