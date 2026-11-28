
public class PatientHashTable {

    private static class Entry {

        int key;
        Patient patient;
        Entry next;

        Entry(int key, Patient patient) {

            this.key = key;
            this.patient = patient;
        }
    }

    private Entry[] table;

    private int size;

    private long collisionCount;

    private int resizeCount;

    private static final double LOAD_FACTOR = 0.75;

    public PatientHashTable() {

        table = new Entry[16];

        size = 0;
    }

    private int hash(int key) {

        return Math.floorMod(key, table.length);
    }

    public void put(Patient patient) {

        int key = patient.getId();

        int index = hash(key);

        Entry current = table[index];

        while (current != null) {

            if (current.key == key) {

                current.patient = patient;
                return;
            }

            current = current.next;
        }

        if (size + 1 > table.length * LOAD_FACTOR) {

            resize();

            index = hash(key);
        }

        if (table[index] != null) {

            collisionCount++;
        }

        Entry entry = new Entry(key, patient);

        entry.next = table[index];

        table[index] = entry;

        size++;
    }

    public Patient get(int key) {

        int index = hash(key);

        Entry current = table[index];

        while (current != null) {

            if (current.key == key) {

                return current.patient;
            }

            current = current.next;
        }

        return null;
    }

    public boolean contains(int key) {

        return get(key) != null;
    }

    public boolean remove(int key) {

        int index = hash(key);

        Entry current = table[index];

        Entry previous = null;

        while (current != null) {

            if (current.key == key) {

                if (previous == null) {

                    table[index] = current.next;

                } else {

                    previous.next = current.next;
                }

                size--;

                return true;
            }

            previous = current;

            current = current.next;
        }

        return false;
    }

    private void resize() {

        Entry[] oldTable = table;

        table = new Entry[oldTable.length * 2];

        resizeCount++;

        for (Entry entry : oldTable) {

            Entry current = entry;

            while (current != null) {

                Entry next = current.next;

                int index = hash(current.key);

                current.next = table[index];

                table[index] = current;

                current = next;
            }
        }
    }

    public int size() {

        return size;
    }

    public int getCapacity() {

        return table.length;
    }

    public long getCollisionCount() {

        return collisionCount;
    }

    public int getResizeCount() {

        return resizeCount;
    }

    public double getLoadFactor() {

        return (double) size / table.length;
    }

    public int getLongestChain() {

        int longest = 0;

        for (Entry entry : table) {

            int length = 0;

            Entry current = entry;

            while (current != null) {

                length++;

                current = current.next;
            }

            longest = Math.max(longest, length);
        }

        return longest;
    }

    public boolean isEmpty() {

        return size == 0;
    }
}
