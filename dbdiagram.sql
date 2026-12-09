
Table admins {
  id int [pk, increment]
  name varchar(50) [not null]
  email varchar(100) [not null, unique]
  phone varchar(20) [not null, unique]
  password varchar(255) [not null]
  is_deleted tinyint(1) [not null, default: 0]
  deleted_at datetime
  created_at datetime [not null, default: `CURRENT_TIMESTAMP`]
  updated_at datetime [note: 'ON UPDATE CURRENT_TIMESTAMP']
}

Table appointments {
  id int [pk, increment]
  user_id int [not null]
  vehicle_id int [not null]
  worker_id int [not null]
  appointment_datetime datetime [not null]
  end_datetime datetime [not null]
  status enum('pending','confirmed','in_progress','completed','cancelled','no_show') [not null, default: 'confirmed']
  cancelled_at datetime
  notes text
  total_price int [not null]
  price_percent int [not null, default: 100]
  created_at datetime [not null, default: `CURRENT_TIMESTAMP`]
  updated_at datetime

  indexes {
    (id, worker_id, vehicle_id) [unique, name: 'unique key']
    (appointment_datetime, status) [name: 'idx_appointments_date_status']
    user_id [name: 'idx_appointments_user']
    vehicle_id [name: 'idx_appointments_vehicle']
    (worker_id, appointment_datetime) [name: 'idx_appointments_worker_date']
    (vehicle_id, user_id) [name: 'fk_appointments_vehicle_owner']
  }
}

Table appointment_services {
  id int [pk, increment]
  appointment_id int [not null]
  service_id int [not null]
  price int [not null]

  indexes {
    (appointment_id, service_id) [unique, name: 'uq_appt_services']
    service_id [name: 'idx_appt_services_service']
  }
}

Table appointment_slots {
  appointment_id int [not null]
  worker_id int [not null]
  vehicle_id int [not null]
  slot_date date [not null]
  slot_start time [not null]

  indexes {
    (appointment_id, slot_date, slot_start) [pk]
    (worker_id, slot_date, slot_start) [unique, name: 'uq_slots_worker']
    (vehicle_id, slot_date, slot_start) [unique, name: 'uq_slots_vehicle']
    (appointment_id, worker_id, vehicle_id) [name: 'fk_slots_appointment']
  }
}

Table auth_tokens {
  id int [pk, increment]
  user_id int
  admin_id int
  worker_id int
  type enum('emailVerification','passwordReset','session') [not null]
  token_hash varchar(255) [not null, unique]
  expires_at datetime [not null]
  used_at datetime
  created_at datetime [not null, default: `CURRENT_TIMESTAMP`]
  attempts int [not null, default: 0]

  indexes {
    (user_id, type) [name: 'idx_user_tokens_user_type']
    (admin_id, type) [name: 'idx_user_tokens_admin_type']
    (worker_id, type) [name: 'idx_user_tokens_worker_type']
  }
}

Table closed_days {
  closed_date date [pk]
  reason varchar(100)
  created_at datetime [not null, default: `CURRENT_TIMESTAMP`]
}

Table coupons {
  id int [pk, increment]
  code varchar(30) [not null, unique]
  description text
  discount_type enum('percent','flat') [not null]
  discount_value int [not null]
  loyalty_level enum('bronze','silver','gold','platinum','diamond') [not null]
  valid_from date
  valid_until date
  active tinyint(1) [not null, default: 1]
  created_at datetime [not null, default: `CURRENT_TIMESTAMP`]
  updated_at datetime [note: 'ON UPDATE CURRENT_TIMESTAMP']
}

Table payments {
  id int [pk, increment]
  appointment_id int [not null, unique]
  coupon_id int
  amount int [not null]
  discount_amount int [not null, default: 0]
  payment_method enum('cash') [not null, default: 'cash']
  payment_status enum('unpaid','paid') [not null, default: 'unpaid']
  payment_date datetime
  collected_by_worker_id int
  created_at datetime [not null, default: `CURRENT_TIMESTAMP`]
  updated_at datetime [note: 'ON UPDATE CURRENT_TIMESTAMP']

  indexes {
    coupon_id [name: 'idx_payments_coupon']
    collected_by_worker_id [name: 'idx_payments_worker']
  }
}

Table reviews {
  id int [pk, increment]
  appointment_id int [not null, unique]
  rating tinyint [not null]
  comment text
  created_at datetime [not null, default: `CURRENT_TIMESTAMP`]
}

Table services {
  id int [pk, increment]
  name varchar(100) [not null]
  description text
  price int [not null]
  duration_minutes int [not null]
  active tinyint(1) [not null, default: 1]
  created_at datetime [not null, default: `CURRENT_TIMESTAMP`]
  updated_at datetime [note: 'ON UPDATE CURRENT_TIMESTAMP']
}

Table shop_hours {
  id tinyint [pk]
  opening_time time [not null]
  closing_time time [not null]
}

Table users {
  id int [pk, increment]
  name varchar(50) [not null]
  email varchar(100) [not null, unique]
  email_verified tinyint(1) [not null, default: 0]
  phone varchar(20) [not null, unique]
  password varchar(255) [not null]
  xp_points int [not null, default: 0]
  loyalty_level enum('BRONZE','SILVER','GOLD','PLATINUM','DIAMOND') [not null, default: 'BRONZE']
  is_deleted tinyint(1) [not null, default: 0]
  deleted_at datetime
  created_at datetime [not null, default: `CURRENT_TIMESTAMP`]
  updated_at datetime [note: 'ON UPDATE CURRENT_TIMESTAMP']
}

Table vehicles {
  id int [pk, increment]
  user_id int [not null]
  brand enum('alfa_romeo','audi','bmw','chevrolet','citroen','cupra','dacia','ducati','fiat','ford','harley_davidson','honda','hyundai','iveco','jaguar','jeep','kawasaki','kia','land_rover','lexus','man','mazda','mercedes_benz','mini','mitsubishi','nissan','opel','peugeot','porsche','renault','scania','seat','skoda','smart','subaru','suzuki','tesla','toyota','volkswagen','volvo','yamaha','other')
  license_plate varchar(20)
  vehicle_type enum('sedan','suv','truck','van','other')
  is_deleted tinyint(1) [not null, default: 0]
  deleted_at datetime
  created_at datetime [not null, default: `CURRENT_TIMESTAMP`]
  updated_at datetime [note: 'ON UPDATE CURRENT_TIMESTAMP']
  active_license_plate varchar(20) [unique, note: 'STORED generated column: IF(is_deleted = 0, license_plate, NULL)']

  indexes {
    (id, user_id) [unique, name: 'uq_vehicles_id_user']
    user_id [name: 'idx_vehicles_user']
  }
}

Table workers {
  id int [pk, increment]
  first_name varchar(50) [not null]
  last_name varchar(50) [not null]
  phone varchar(20) [not null, unique]
  email varchar(100) [not null, unique]
  password varchar(255) [not null]
  work_start time [not null, default: '09:00:00']
  work_end time [not null, default: '16:00:00']
  is_deleted tinyint(1) [not null, default: 0]
  deleted_at datetime
  created_at datetime [not null, default: `CURRENT_TIMESTAMP`]
  updated_at datetime [note: 'ON UPDATE CURRENT_TIMESTAMP']
}

Table worker_time_off {
  id int [pk, increment]
  worker_id int [not null]
  start_date date [not null]
  end_date date
  reason text
  created_at datetime [not null, default: `CURRENT_TIMESTAMP`]

  indexes {
    (worker_id, start_date, end_date) [name: 'idx_time_off_worker_dates']
  }
}

Table xp_transactions {
  id int [pk, increment]
  appointment_id int [not null, unique]
  xp_earned int [not null]
  description text
  created_at datetime [not null, default: `CURRENT_TIMESTAMP`]
}

// ---------------------------------------------------------------
// Relationships
// ---------------------------------------------------------------

Ref fk_appointments_user: appointments.user_id > users.id
Ref fk_appointments_vehicle: appointments.vehicle_id > vehicles.id
Ref fk_appointments_vehicle_owner: appointments.(vehicle_id, user_id) > vehicles.(id, user_id)
Ref fk_appointments_worker: appointments.worker_id > workers.id

Ref fk_appt_services_appointment: appointment_services.appointment_id > appointments.id
Ref fk_appt_services_service: appointment_services.service_id > services.id

Ref fk_slots_appointment: appointment_slots.(appointment_id, worker_id, vehicle_id) > appointments.(id, worker_id, vehicle_id) [update: cascade]
Ref fk_slots_vehicle: appointment_slots.vehicle_id > vehicles.id
Ref fk_slots_worker: appointment_slots.worker_id > workers.id

Ref fk_user_tokens_admin: auth_tokens.admin_id > admins.id
Ref fk_user_tokens_user: auth_tokens.user_id > users.id
Ref fk_user_tokens_worker: auth_tokens.worker_id > workers.id

Ref fk_payments_appointment: payments.appointment_id - appointments.id
Ref fk_payments_coupon: payments.coupon_id > coupons.id
Ref fk_payments_worker: payments.collected_by_worker_id > workers.id

Ref fk_reviews_appointment: reviews.appointment_id - appointments.id

Ref fk_vehicles_user: vehicles.user_id > users.id [delete: cascade, update: cascade]

Ref fk_time_off_worker: worker_time_off.worker_id > workers.id

Ref fk_xp_appointment: xp_transactions.appointment_id - appointments.id
