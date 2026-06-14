import sys
sys.stdout.reconfigure(encoding='utf-8')
from rag.vector_database import get_vector_db

db = get_vector_db()
docs = db.collection.get()
print(f'Total: {len(docs["documents"])}')

found = False
for i, d in enumerate(docs['documents']):
    if 'Antigravity' in d:
        print(f"Found Antigravity in doc: {docs['ids'][i]}")
        print(d)
        found = True

if not found:
    print("Antigravity NOT FOUND in database.")
