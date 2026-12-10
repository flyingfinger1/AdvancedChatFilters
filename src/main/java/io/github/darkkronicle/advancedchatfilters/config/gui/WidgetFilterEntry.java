/*
 * Copyright (C) 2021 DarkKronicle
 *
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */
package io.github.darkkronicle.advancedchatfilters.config.gui;

import com.mojang.blaze3d.platform.InputConstants;
import fi.dy.masa.malilib.gui.GuiBase;
import fi.dy.masa.malilib.gui.button.ButtonBase;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.button.ButtonOnOff;
import fi.dy.masa.malilib.gui.button.IButtonActionListener;
import fi.dy.masa.malilib.gui.interfaces.ITextFieldListener;
import fi.dy.masa.malilib.gui.widgets.WidgetBase;
import fi.dy.masa.malilib.gui.widgets.WidgetListEntryBase;
import fi.dy.masa.malilib.gui.wrappers.TextFieldWrapper;
import fi.dy.masa.malilib.render.GuiContext;
import fi.dy.masa.malilib.render.RenderUtils;
import fi.dy.masa.malilib.util.StringUtils;
import io.github.darkkronicle.advancedchatcore.config.gui.widgets.WidgetIntBox;
import io.github.darkkronicle.advancedchatcore.util.Colors;
import io.github.darkkronicle.advancedchatfilters.FiltersHandler;
import io.github.darkkronicle.advancedchatfilters.config.Filter;
import io.github.darkkronicle.advancedchatfilters.config.FiltersConfigStorage;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/*
   This class is based heavily off of https://github.com/maruohon/minihud/blob/d565d39c68bdcd3ed1e1cf2007491e03d9659f34/src/main/java/fi/dy/masa/minihud/gui/widgets/WidgetShapeEntry.java#L19 which is off the GNU LGPL

*/
@Environment(EnvType.CLIENT)
public class WidgetFilterEntry extends WidgetListEntryBase<Filter> {

    private final WidgetListFilters parent;
    private final boolean isOdd;
    private final List<String> hoverLines;
    private final int buttonStartX;
    private final Filter filter;
    private final TextFieldWrapper<WidgetIntBox> num;

    public WidgetFilterEntry(
            int x,
            int y,
            int width,
            int height,
            boolean isOdd,
            Filter filter,
            int listIndex,
            WidgetListFilters parent) {
        super(x, y, width, height, filter, listIndex);
        this.parent = parent;
        this.isOdd = isOdd;
        this.hoverLines = filter.getWidgetHoverLines();
        this.filter = filter;

        y += 1;

        int pos = x + width - 2;
        WidgetIntBox num =
                new WidgetIntBox(pos - 40, y, 40, 20, Minecraft.getInstance().font);
        num.setValue(filter.getOrder().toString());
        num.setApply(
                () -> {
                    Integer order = num.getInt();
                    if (order == null) {
                        order = 0;
                    }
                    this.filter.setOrder(order);
                    if (parent.filter == null) {
                        Collections.sort(FiltersConfigStorage.FILTERS);
                    }
                    FiltersHandler.getInstance().loadFilters();
                    this.parent.refreshEntries();
                });
        this.num =
                new TextFieldWrapper<>(
                        num,
                        new ITextFieldListener<WidgetIntBox>() {
                            @Override
                            public boolean onTextChange(WidgetIntBox textField) {
                                return false;
                            }

                            @Override
                            public boolean onGuiClosed(WidgetIntBox textField) {
                                Integer order = num.getInt();
                                if (order == null) {
                                    order = 0;
                                }
                                filter.setOrder(order);
                                Collections.sort(FiltersConfigStorage.FILTERS);
                                return false;
                            }
                        });
        this.parent.addTextField(this.num);
        pos -= num.getWidth() + 2;
        pos -= addButton(pos, y, ButtonListener.Type.REMOVE, FiltersConfigStorage.FILTERS::remove);
        pos -=
                addOnOffButton(
                        pos,
                        y,
                        ButtonListener.Type.ACTIVE,
                        filter.getActive().config.getBooleanValue());
        pos -= addButton(pos, y, ButtonListener.Type.CONFIGURE, null);

        buttonStartX = pos;
    }

    protected int addButton(int x, int y, ButtonListener.Type type, Consumer<Filter> remove) {
        ButtonGeneric button = new ButtonGeneric(x, y, -1, true, type.getDisplayName());
        this.addButton(button, new ButtonListener(type, this, remove));

        return button.getWidth() + 1;
    }

    private int addOnOffButton(int xRight, int y, ButtonListener.Type type, boolean isCurrentlyOn) {
        ButtonOnOff button = new ButtonOnOff(xRight, y, -1, true, type.translate, isCurrentlyOn);
        this.addButton(button, new ButtonListener(type, this));

        return button.getWidth() + 1;
    }

    @Override
    public void render(GuiContext ctx, boolean selected) {
        int mouseX = ctx.mouseX();
        int mouseY = ctx.mouseY();
        // Draw a lighter background for the hovered and the selected entry
        if (selected || this.isMouseOver(mouseX, mouseY)) {
            RenderUtils.drawRect(ctx,
                    this.x,
                    this.y,
                    this.width,
                    this.height,
                    Colors.getInstance().getColorOrWhite("listhover").color());
        } else if (this.isOdd) {
            RenderUtils.drawRect(ctx,
                    this.x,
                    this.y,
                    this.width,
                    this.height,
                    Colors.getInstance().getColorOrWhite("list1").color());
        } else {
            RenderUtils.drawRect(ctx,
                    this.x,
                    this.y,
                    this.width,
                    this.height,
                    Colors.getInstance().getColorOrWhite("list2").color());
        }
        String name = this.filter.getName().config.getStringValue();
        this.drawString(ctx,
                this.x + 4,
                this.y + 7,
                Colors.getInstance().getColorOrWhite("white").color(),
                name
        );


        this.drawTextFields(ctx, mouseX, mouseY);

        super.render(ctx, selected);
    }

    @Override
    public void postRenderHovered(GuiContext ctx, boolean selected) {
        int mouseX = ctx.mouseX();
        int mouseY = ctx.mouseY();
        super.postRenderHovered(ctx, selected);

        if (mouseX >= this.x
                && mouseX < this.buttonStartX
                && mouseY >= this.y
                && mouseY <= this.y + this.height) {
            RenderUtils.drawHoverText(ctx, mouseX, mouseY, this.hoverLines);
        }
    }

    private static class ButtonListener implements IButtonActionListener {

        private final Type type;
        private final WidgetFilterEntry parent;
        private final Consumer<Filter> remove;

        public ButtonListener(Type type, WidgetFilterEntry parent) {
            this(type, parent, null);
        }

        public ButtonListener(Type type, WidgetFilterEntry parent, Consumer<Filter> remove) {
            this.parent = parent;
            this.type = type;
            this.remove = remove;
        }

        @Override
        public void actionPerformedWithButton(ButtonBase button, int mouseButton) {
            if (type == Type.REMOVE) {
                if (remove != null) {
                    remove.accept(parent.filter);
                }
                parent.parent.refreshEntries();
                FiltersHandler.getInstance().loadFilters();
            } else if (type == Type.ACTIVE) {
                this.parent
                        .filter
                        .getActive()
                        .config
                        .setBooleanValue(!this.parent.filter.getActive().config.getBooleanValue());
                FiltersHandler.getInstance().loadFilters();
                parent.parent.refreshEntries();
            } else if (type == Type.CONFIGURE) {
                GuiBase.openGui(new GuiFilterEditor(parent.filter, parent.parent.getParent()));
            }
        }

        public enum Type {
            CONFIGURE("configure"),
            REMOVE("remove"),
            ACTIVE("active");

            private final String translate;

            Type(String name) {
                this.translate = translate(name);
            }

            private static String translate(String key) {
                return "advancedchatfilters.config.filtermenu." + key;
            }

            public String getDisplayName() {
                return StringUtils.translate(translate);
            }
        }
    }

    @Override
    protected boolean onKeyTypedImpl(KeyEvent keyEvent) {
        if (this.num != null && this.num.isFocused()) {
            if (keyEvent.input() == InputConstants.KEY_RETURN) {
                this.num.textField().getApply().run();
                return true;
            } else {
                return this.num.onKeyTyped(keyEvent);
            }
        }

        return false;
    }

    @Override
    protected boolean onCharTypedImpl(CharacterEvent characterEvent) {
        if (this.num != null && this.num.onCharTyped(characterEvent)) {
            return true;
        }

        return super.onCharTypedImpl(characterEvent);
    }

    @Override
    protected boolean onMouseClickedImpl(MouseButtonEvent mouseButtonEvent, boolean doubleClick) {
        if (super.onMouseClickedImpl(mouseButtonEvent, doubleClick)) {
            return true;
        }

        boolean ret = false;

        int mouseX = (int) mouseButtonEvent.x();
        int mouseY = (int) mouseButtonEvent.y();

        if (this.num != null) {
            ret = this.num.textField().mouseClicked(mouseButtonEvent, doubleClick);
        }

        if (!this.subWidgets.isEmpty()) {
            for (WidgetBase widget : this.subWidgets) {
                ret |=
                        widget.isMouseOver(mouseX, mouseY)
                                && widget.onMouseClicked(mouseButtonEvent, doubleClick);
            }
        }

        return ret;
    }

    protected void drawTextFields(GuiContext ctx, int mouseX, int mouseY) {
        if (this.num != null) {
            this.num.draw(ctx);
        }
    }
}
