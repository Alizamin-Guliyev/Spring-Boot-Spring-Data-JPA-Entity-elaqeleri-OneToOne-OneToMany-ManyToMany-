#!/usr/bin/env bash
# Hissə D – Isolation Level demo.
# Hər ssenari iki dəfə işləyir: əvvəl zəif, sonra güclü isolation səviyyəsi ilə.
# Windows-da Git Bash ilə işlədin:  bash scripts/isolation-demo.sh
# Tətbiq işləməlidir (seed data: context dev).

BASE=http://localhost:8080/JPA_Entity/api
ISO=$BASE/isolation
DELAY=${DELAY:-8000}

line() { echo; echo "=================== $1 ==================="; }

# ---------- D1: Non-repeatable read (departament 1, işçi 2) ----------
d1() {
  local isolation=$1 salary=$2
  line "D1 non-repeatable read – $isolation"
  curl -s "$ISO/departments/1/salary-report?isolation=$isolation&delayMs=$DELAY" &
  sleep 2
  echo "-> PUT /employees/2 salary=$salary (gözləmə zamanı)"
  curl -s -o /dev/null -X PUT "$BASE/employees/2" -H 'Content-Type: application/json' \
    -d "{\"name\":\"Leyla\",\"surname\":\"Aliyeva\",\"salary\":$salary,\"departmentId\":1}"
  wait
  echo
}

# ---------- D2: Lost update (işçi 1, iki paralel +100) ----------
d2() {
  local isolation=$1
  line "D2 lost update – $isolation"
  echo "Əvvəl: $(curl -s "$BASE/employees/1")"
  { curl -s -X POST "$ISO/employees/1/raise?amount=100&isolation=$isolation&delayMs=$DELAY"; echo; } &
  sleep 0.5
  { curl -s -X POST "$ISO/employees/1/raise?amount=100&isolation=$isolation&delayMs=$DELAY"; echo; } &
  wait
  echo "Sonra: $(curl -s "$BASE/employees/1")"
}

# ---------- D3: Write skew (kurs 5 "Git Basics", capacity 1, tələbə 6 və 7) ----------
d3() {
  local isolation=$1
  line "D3 write skew – $isolation"
  # əvvəlki işdən qalan yazılmaları təmizləyirik
  curl -s -o /dev/null -X DELETE "$BASE/students/6/courses/5"
  curl -s -o /dev/null -X DELETE "$BASE/students/7/courses/5"
  { curl -s -X POST "$ISO/courses/5/enroll/6?isolation=$isolation&delayMs=$DELAY"; echo; } &
  { curl -s -X POST "$ISO/courses/5/enroll/7?isolation=$isolation&delayMs=$DELAY"; echo; } &
  wait
  echo "Kurs 5-dəki tələbə sayı (capacity 1): $(curl -s "$BASE/courses/5/students/count")"
}

d1 READ_COMMITTED 3500
d1 REPEATABLE_READ 3800

d2 READ_COMMITTED
d2 REPEATABLE_READ

d3 REPEATABLE_READ
d3 SERIALIZABLE
