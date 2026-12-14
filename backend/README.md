# aws-personal – Backend batch (syncJob)

Il batch prende i file caricati in S3 `input/`, controlla i loro metadati su DynamoDB,
li trasforma e scrive il risultato in S3 `output/` (o `error/` se scartati), aggiornando lo stato su DynamoDB.

## syncJob

```
SYNC_SETUP      scarica S3 input/ -> work/input/
SYNC_METADATA   per ogni file: metadati su DynamoDB presenti e validi?  -> work/matched/ | work/error/
SYNC_TRANSFORM  work/matched/ -> work/output/   (se fallisce -> work/error/)
SYNC_CLEANUP    work/output/ -> S3 output/ + statoSync OK
                work/error/  -> S3 error/  + statoSync KO (con motivo)
                cancella i file da S3 input/ e la cartella work/
```
Lancio: `java -jar processor-job.jar syncJob` (exit code 0 = ok, 1 = fallito, 2 = job sconosciuto).

## Struttura del codice

| Package | Contenuto |
|---|---|
| `BatchApplication` | Avvio: sceglie il job dall'argomento |
| `config` | `AwsProperties`, `BatchProperties` (application.yml tipizzato), client S3 e DynamoDB |
| `constants` | Nomi job, chiavi dell'ExecutionContext, cartelle locali |
| `job.sync` | `SyncJobConfiguration` (job + step), `SyncSteps`, `tasklet/` (un tasklet per step) |
| `listener` | `JobLogListener`: batchId nei log, esito e durata |
| `model` | `FileMetadata` (riga DynamoDB), `TipoFile`, `StatoSync` |
| `repository` | `MetadataRepository` (DynamoDB) |
| `service` | `S3Service`, `MetadataValidator` (regole), `transform/` (una trasformazione per tipo) |
| `util` | `LocalFiles`, `JobContext` |

## Modello dei metadati (tabella DynamoDB)

Tabella `aws-personal-file-metadata`, chiave di partizione **`fileKey`** (String) = chiave S3 del file.

| Campo | Chi lo scrive | Esempio |
|---|---|---|
| `fileKey` | Lambda | `input/3f2a-ordini.csv` |
| `nomeOriginale`, `tipoFile`, `contentType` | Lambda | `ordini.csv`, `CSV`, `text/csv` |
| `dimensioneBytes`, `checksumSha256` | Lambda | `241`, `ba78...` |
| `caricatoDa` | Lambda (dalla UI) | `lorenzo` |
| `metadati` (mappa) | Lambda | CSV: `numeroRighe`, `colonne` · EML: `mittente`, `destinatario`, `oggetto`, `dataInvio` · PDF: `numeroPagine` |
| `statoLambda`, `erroreLambda` | Lambda | `OK` |
| `statoSync` | Lambda (`PENDING`) → Batch (`OK`/`KO`) | `OK` |
| `erroreSync`, `outputKey` | Batch | `Metadati obbligatori mancanti: colonne`, `output/ordini.csv` |
| `createdAt`, `updatedAt` | Lambda / Batch | ISO-8601 |

Le regole di validità (estensioni, dimensione massima, metadati obbligatori per tipo) sono in `application.yml` → `batch.rules`.

## Prova manuale (prima che esista la Lambda)
1. DynamoDB → *Create table* `aws-personal-file-metadata`, partition key `fileKey` (String), capacità **On-demand**.
2. *Explore items* → *Create item* → vista JSON → incolla `samples/dynamodb-item-ordini.json`.
3. S3 → carica `samples/ordini.csv` in `input/` (chiave `input/ordini.csv`, uguale a `fileKey`).
4. Sulla EC2: `java -jar /opt/aws-personal/processor-job.jar syncJob`.
5. Atteso: `output/ordini.csv` normalizzato su S3, `statoSync = OK` su DynamoDB, `input/` vuota.
   Per vedere un KO: togli `colonne` dai metadati e rilancia.

## Configurazione (variabili d'ambiente)
`APP_BUCKET`, `AWS_REGION`, `APP_TABLE`, `BATCH_WORK_DIR` (vedi `infra/ec2-user-data.sh`).
Permessi del ruolo EC2: `infra/iam-policy-ec2.json` (sostituisci `NOME-BUCKET` e `ACCOUNT-ID`).

## Aprire in IntelliJ
*File → Open* → `backend/pom.xml` → *Open as Project*. Java 21.
Lombok: IntelliJ lo supporta già; se chiede di abilitare l'annotation processing, accetta.
