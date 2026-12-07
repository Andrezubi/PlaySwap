using System.Security.Cryptography;
using System.Text;
using FirebaseAdmin.Messaging;
using Google.Cloud.Firestore;
using PlaySwap.Application;

internal sealed class FirebasePush(
    Lazy<(FirestoreDb Store, FirebaseMessaging Messaging)> firebase, string environment, ILogger<FirebasePush> logger) : IPushDelivery
{
    private FirestoreDb Db => firebase.Value.Store;

    private CollectionReference Devices => Db.Collection("playswapPushEnvironments").Document(environment)
        .Collection("devices");

    private DocumentReference Device(string token) =>
        Devices.Document(Convert.ToHexString(SHA256.HashData(Encoding.UTF8.GetBytes(token))));

    public Task Register(uint user, string token) => Device(token).SetAsync(new Dictionary<string, object>
    {
        ["userId"] = (long)user,
        ["token"] = token
    });

    public Task Remove(uint user, string token) => Db.RunTransactionAsync(async transaction =>
    {
        var device = Device(token);
        var snapshot = await transaction.GetSnapshotAsync(device);
        if (snapshot.Exists && snapshot.GetValue<long>("userId") == user)
            transaction.Delete(device);
    });

    public async Task Notify(uint recipient, string type)
    {
        using var timeout = new CancellationTokenSource(TimeSpan.FromSeconds(5));
        try
        {
            var devices = await Devices.WhereEqualTo("userId", (long)recipient).GetSnapshotAsync(timeout.Token);
            var body = type switch
            {
                "ExchangeProposed" => "Recibiste una propuesta de intercambio.",
                "ExchangeAccepted" => "Aceptaron tu propuesta de intercambio.",
                "NewMessage" => "Recibiste un mensaje nuevo.",
                _ => "Tienes una notificación nueva."
            };
            await Task.WhenAll(devices.Documents.Select(async device =>
            {
                try
                {
                    await firebase.Value.Messaging.SendAsync(new FirebaseAdmin.Messaging.Message
                    {
                        Token = device.GetValue<string>("token"),
                        Notification = new FirebaseAdmin.Messaging.Notification { Title = "PlaySwap", Body = body },
                        Android = new AndroidConfig
                        {
                            Priority = Priority.High,
                            Notification = new AndroidNotification { ChannelId = "playswap_events", Sound = "default" }
                        }
                    }, timeout.Token);
                }
                catch (FirebaseMessagingException error) when (error.MessagingErrorCode == MessagingErrorCode.Unregistered)
                {
                    await Remove(recipient, device.GetValue<string>("token"));
                }
                catch (FirebaseMessagingException error)
                {
                    logger.LogWarning("FCM delivery failed with code {Code}", error.MessagingErrorCode);
                }
            }));
        }
        catch (Exception error)
        {
            logger.LogWarning("Push dispatch failed ({ErrorType})", error.GetType().Name);
        }
    }
}
