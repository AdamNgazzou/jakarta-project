#!/usr/bin/env bash
# End-to-end smoke test of a running deployment (dev or prod), using curl only.
# Exercises the main flow through the real web pages and the real API:
#   login (with CSRF) -> register member -> checkout -> return twice (idempotent)
#   + role checks (401/403), CSRF rejection, error handling.
#
# Usage: deploy/smoke-test.sh [base-url] [librarian-user] [librarian-pass] [admin-user] [admin-pass]
# Defaults match the dev demo accounts.
set -u
BASE=${1:-http://localhost:8080/library}
LIB_USER=${2:-librarian}; LIB_PASS=${3:-librarian-test-pw}
ADM_USER=${4:-admin};     ADM_PASS=${5:-admin-test-pw}

TMP=$(mktemp -d); trap 'rm -rf "$TMP"' EXIT
PASS=0; FAIL=0
check() { # check <description> <expected> <actual>
  if [ "$2" = "$3" ]; then PASS=$((PASS+1)); echo "  ok   $1 ($3)";
  else FAIL=$((FAIL+1)); echo "  FAIL $1: expected $2, got $3"; fi
}
token() { # token <cookie-jar> <page>: CSRF token embedded in a page
  curl -s -b "$1" -c "$1" "$BASE$2" | grep -o 'name="csrfToken" value="[^"]*"' | head -1 | sed 's/.*value="//;s/"$//'
}
login() { # login <jar> <user> <pass>
  local t; t=$(token "$1" /login)
  curl -s -o /dev/null -w "%{http_code}" -b "$1" -c "$1" --data-urlencode "csrfToken=$t" \
       --data-urlencode "username=$2" --data-urlencode "password=$3" "$BASE/login"
}
status() { curl -s -o /dev/null -w "%{http_code}" "$@"; }

echo "Smoke test against $BASE"
echo "[public]"
check "catalogue page"              200 "$(status "$BASE/catalog?q=a")"
check "book page, non-numeric id"   400 "$(status "$BASE/catalog/book?id=abc")"
check "book page, unknown id"       404 "$(status "$BASE/catalog/book?id=999999")"
check "no stack trace on 404 page"  0   "$(curl -s "$BASE/catalog/book?id=999999" | grep -c 'Exception')"
check "staff page anonymous -> login redirect" 302 "$(status "$BASE/librarian/dashboard")"

echo "[login]"
LJ=$TMP/lib.txt; AJ=$TMP/adm.txt
check "wrong password"              401 "$(t=$(token "$LJ" /login); status -b "$LJ" -c "$LJ" --data-urlencode "csrfToken=$t" -d username="$LIB_USER" -d password=wrong "$BASE/login")"
check "login without CSRF token"    403 "$(status -b "$LJ" -c "$LJ" -d username="$LIB_USER" --data-urlencode "password=$LIB_PASS" "$BASE/login")"
BEFORE=$(grep JSESSIONID "$LJ" | awk '{print $7}')
check "librarian login redirects"   302 "$(login "$LJ" "$LIB_USER" "$LIB_PASS")"
AFTER=$(grep JSESSIONID "$LJ" | awk '{print $7}')
check "session id changes at login" yes "$([ -n "$AFTER" ] && [ "$BEFORE" != "$AFTER" ] && echo yes || echo no)"
check "admin login redirects"       302 "$(login "$AJ" "$ADM_USER" "$ADM_PASS")"
check "dashboard as librarian"      200 "$(status -b "$LJ" "$BASE/librarian/dashboard")"
check "admin page as librarian"     403 "$(status -b "$LJ" "$BASE/admin/books")"
check "admin page as admin"         200 "$(status -b "$AJ" "$BASE/admin/books")"

echo "[admin: book + copy]"
T=$(token "$AJ" /admin/books)
SUFFIX=$(date +%s)
ISBN="97800000${SUFFIX: -5}"
CAT=$(curl -s -b "$AJ" "$BASE/api/books" | grep -o '"categoryId":[0-9]*' | head -1 | cut -d: -f2)
if [ -z "$CAT" ]; then # empty database (production): create a category first
  T=$(token "$AJ" /admin/categories)
  curl -s -o /dev/null -b "$AJ" -c "$AJ" --data-urlencode "csrfToken=$T" -d "name=Smoke $SUFFIX" "$BASE/admin/categories"
  CAT=$(curl -s -b "$AJ" "$BASE/admin/categories" | grep -o 'catalog?category=[0-9]*' | tail -1 | cut -d= -f2)
  T=$(token "$AJ" /admin/books)
fi
LOC=$(curl -s -o /dev/null -w "%{redirect_url}" -b "$AJ" -c "$AJ" --data-urlencode "csrfToken=$T" \
      -d "title=Smoke Test Book $SUFFIX" -d "author=Tester" -d "isbn=$ISBN" -d "publicationYear=2020" -d "categoryId=$CAT" "$BASE/admin/books")
BOOK_ID=${LOC##*id=}
check "book created (PRG redirect)" yes "$([[ "$BOOK_ID" =~ ^[0-9]+$ ]] && echo yes || echo no)"
check "duplicate ISBN -> 409"       409 "$(status -b "$AJ" --data-urlencode "csrfToken=$T" -d "title=Dup" -d "author=X" -d "isbn=$ISBN" -d "categoryId=$CAT" "$BASE/admin/books")"
check "invalid year -> 400"         400 "$(status -b "$AJ" --data-urlencode "csrfToken=$T" -d "title=Bad" -d "author=X" -d "isbn=9781111111111" -d "publicationYear=abc" -d "categoryId=$CAT" "$BASE/admin/books")"
BARCODE="SMK-$SUFFIX"
check "add copy (PRG redirect)"     302 "$(status -b "$AJ" --data-urlencode "csrfToken=$T" -d action=add -d "bookId=$BOOK_ID" -d "barcode=$BARCODE" "$BASE/admin/copies")"
COPY_ID=$(curl -s "$BASE/api/books/$BOOK_ID/copies" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)

echo "[librarian: member + checkout + return]"
T=$(token "$LJ" /librarian/members)
LOC=$(curl -s -o /dev/null -w "%{redirect_url}" -b "$LJ" -c "$LJ" --data-urlencode "csrfToken=$T" \
      -d "fullName=Smoke Member" -d "email=smoke$SUFFIX@example.edu" "$BASE/librarian/members")
MEMBER_ID=${LOC##*id=}
check "member registered"           yes "$([[ "$MEMBER_ID" =~ ^[0-9]+$ ]] && echo yes || echo no)"
check "duplicate email -> 409"      409 "$(status -b "$LJ" --data-urlencode "csrfToken=$T" -d "fullName=Again" -d "email=smoke$SUFFIX@example.edu" "$BASE/librarian/members")"
MEMBER_NO=$(curl -s -b "$LJ" "$BASE/api/members/$MEMBER_ID" | grep -o '"memberNo":"[^"]*"' | cut -d'"' -f4)
T=$(token "$LJ" /librarian/checkout)
check "select member at desk"       302 "$(status -b "$LJ" --data-urlencode "csrfToken=$T" -d action=selectMember -d "memberNo=$MEMBER_NO" "$BASE/librarian/checkout")"
check "lend copy"                   302 "$(status -b "$LJ" --data-urlencode "csrfToken=$T" -d action=borrow -d "barcode=$BARCODE" "$BASE/librarian/checkout")"
check "lend same copy again -> 409" 409 "$(status -b "$LJ" --data-urlencode "csrfToken=$T" -d action=borrow -d "barcode=$BARCODE" "$BASE/librarian/checkout")"
DESK=$(curl -s -b "$LJ" "$BASE/librarian/checkout")
check "desk shelf shows the gap"    1 "$(echo "$DESK" | grep -c "class=\"spine on-loan\" href=\"[^\"]*/catalog/book?id=$BOOK_ID#copy-$COPY_ID\"")"
check "copy now ON_LOAN"            ON_LOAN "$(curl -s "$BASE/api/books/$BOOK_ID/copies" | grep -o '"status":"[A-Z_]*"' | head -1 | cut -d'"' -f4)"
LOAN_ID=$(curl -s -b "$LJ" "$BASE/api/members/$MEMBER_ID/loans" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)
T=$(token "$LJ" /librarian/return)
check "return (web)"                302 "$(status -b "$LJ" --data-urlencode "csrfToken=$T" -d "loanId=$LOAN_ID" "$BASE/librarian/return")"
check "return again (web) is harmless" 302 "$(status -b "$LJ" --data-urlencode "csrfToken=$T" -d "loanId=$LOAN_ID" "$BASE/librarian/return")"
check "return desk shelf: back in"  1 "$(curl -s -b "$LJ" "$BASE/librarian/return?book=$BOOK_ID" | grep -c "class=\"spine\" href=\"[^\"]*/catalog/book?id=$BOOK_ID#copy-$COPY_ID\"")"
check "book page spine -> its row"  2 "$(curl -s "$BASE/catalog/book?id=$BOOK_ID" | grep -c -e "href=\"#copy-$COPY_ID\"" -e "id=\"copy-$COPY_ID\"")"
check "copy AVAILABLE again"        AVAILABLE "$(curl -s "$BASE/api/books/$BOOK_ID/copies" | grep -o '"status":"[A-Z_]*"' | head -1 | cut -d'"' -f4)"
check "member has exactly 1 loan"   1 "$(curl -s -b "$LJ" "$BASE/api/members/$MEMBER_ID/loans" | grep -o '"id":' | wc -l | tr -d ' ')"

echo "[API]"
check "API borrow anonymous -> 401" 401 "$(status -X POST -H 'Content-Type: application/json' -d "{\"copyId\":$COPY_ID,\"memberId\":$MEMBER_ID}" "$BASE/api/loans")"
check "API borrow -> 201"           201 "$(status -b "$LJ" -X POST -H 'Content-Type: application/json' -d "{\"copyId\":$COPY_ID,\"memberId\":$MEMBER_ID}" "$BASE/api/loans")"
check "API borrow taken copy -> 409" 409 "$(status -b "$LJ" -X POST -H 'Content-Type: application/json' -d "{\"copyId\":$COPY_ID,\"memberId\":$MEMBER_ID}" "$BASE/api/loans")"
check "API borrow bad body -> 400"  400 "$(status -b "$LJ" -X POST -H 'Content-Type: application/json' -d '{"copyId":null}' "$BASE/api/loans")"
check "API borrow form post -> 415" 415 "$(status -b "$LJ" -X POST -d "copyId=$COPY_ID" "$BASE/api/loans")"
LOAN2=$(curl -s -b "$LJ" "$BASE/api/members/$MEMBER_ID/loans" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)
check "API return -> alreadyReturned false" false "$(curl -s -b "$LJ" -X PUT "$BASE/api/loans/$LOAN2/return" | grep -o '"alreadyReturned":[a-z]*' | cut -d: -f2)"
check "API return again -> alreadyReturned true" true "$(curl -s -b "$LJ" -X PUT "$BASE/api/loans/$LOAN2/return" | grep -o '"alreadyReturned":[a-z]*' | cut -d: -f2)"
check "API return unknown loan -> 404" 404 "$(status -b "$LJ" -X PUT "$BASE/api/loans/999999/return")"

echo "[logout]"
T=$(token "$LJ" /librarian/dashboard)
check "logout"                      302 "$(status -b "$LJ" -c "$LJ" --data-urlencode "csrfToken=$T" "$BASE/logout")"
check "old session no longer works" 302 "$(status -b "$LJ" "$BASE/librarian/dashboard")"

echo
echo "passed: $PASS  failed: $FAIL"
[ "$FAIL" -eq 0 ]
