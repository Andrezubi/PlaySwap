namespace PlaySwap.Application;

public interface IPushDelivery
{
    Task Notify(uint recipient, string type);
}
