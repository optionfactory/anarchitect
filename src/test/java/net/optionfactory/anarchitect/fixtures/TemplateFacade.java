package net.optionfactory.anarchitect.fixtures;

@FacadeStereotype
public abstract class TemplateFacade {

    protected abstract void load();

    public void change() {
        load();
    }

    public static class Department extends TemplateFacade {

        private final SampleRepository repository = new SampleRepository();

        @Override
        protected void load() {
            repository.save();
        }
    }
}
