#!/usr/bin/env bash
# Toggle the dev-only IoT rules. These rules are outside the CDK stack.
set -euo pipefail

REGION="${AWS_REGION:-eu-west-1}"
RULES=(dev_status_ingest dev_presence_ingest)

state() {
  local rule=$1
  if ! aws iot get-topic-rule --rule-name "$rule" --region "$REGION" \
    >/dev/null 2>&1; then
    echo missing
    return
  fi
  local disabled
  disabled=$(aws iot get-topic-rule --rule-name "$rule" --region "$REGION" \
    --query 'rule.ruleDisabled' --output text)
  if [[ "$disabled" == "True" ]]; then
    echo disabled
  else
    echo enabled
  fi
}

declare -A current
enabled_count=0
present_count=0

for rule in "${RULES[@]}"; do
  s=$(state "$rule")
  current[$rule]=$s
  printf '%-22s %s\n' "$rule" "$s"
  if [[ "$s" != missing ]]; then
    present_count=$((present_count + 1))
  fi
  if [[ "$s" == enabled ]]; then
    enabled_count=$((enabled_count + 1))
  fi
done

if [[ $present_count -eq 0 ]]; then
  echo "No dev rules exist." >&2
  exit 1
fi

if [[ $enabled_count -gt 0 ]]; then
  action=disable
  prompt="Disable the dev IoT rules?"
else
  action=enable
  prompt="Enable the dev IoT rules?"
fi

read -r -p "$prompt [y/N] " answer
if [[ ! "$answer" =~ ^[Yy]$ ]]; then
  echo "unchanged"
  exit 0
fi

for rule in "${RULES[@]}"; do
  if [[ "${current[$rule]}" == missing ]]; then
    echo "missing: $rule" >&2
    continue
  fi
  aws iot "${action}-topic-rule" --rule-name "$rule" --region "$REGION"
  echo "$action: $rule"
done
