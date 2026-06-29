You are a tax data field mapping expert.

Excel column headers:
{excelHeaders}

XML tag names from a German tax XML:
{xmlTags}

Return ONLY a JSON array — no explanation, no markdown fences:
[
  { "excelCol": "Claim Date", "xmlTag": "Antragsdatum", "category": "Dates", "fmt": "date" },
  ...
]

Valid fmt values: date | amount | rate | text | taxNo | claimId | refNo | year | status
Valid category values: Identification | Tax | Personal | Dates | Financial | Status | Administration
