import {describe, expect, it} from 'vitest'
import {mount} from '@vue/test-utils'
import ActivityCard from '../ActivityCard.vue'
import {TestUtils} from '@/test/test-utils'

describe('ActivityCard', () => {
    /*it('should render activity information correctly', () => {
        const mockActivity = TestUtils.createMockActivity({
            name: 'Test Restaurant',
            address: 'Test Address',
            openHours: '9h-18h'
        })

        const wrapper = mount(ActivityCard, {
            props: {
                activity: mockActivity,
                total: 3,
                index: 1
            }
        })

        expect(wrapper.text()).toContain('Test Restaurant')
        expect(wrapper.text()).toContain('Test Address')
        expect(wrapper.text()).toContain('9h-18h')
    })*/

    it('should display correct icon for restaurant type', () => {
        const mockActivity = TestUtils.createMockActivity({
            types: ['restaurant']
        })

        const wrapper = mount(ActivityCard, {
            props: {
                activity: mockActivity,
                total: 3,
                index: 1
            }
        })

        const icon = wrapper.find('.fas.fa-utensils')
        expect(icon.exists()).toBe(true)
    })

    it('should display correct icon for historical type', () => {
        const mockActivity = TestUtils.createMockActivity({
            types: ['historical']
        })

        const wrapper = mount(ActivityCard, {
            props: {
                activity: mockActivity,
                total: 3,
                index: 1
            }
        })

        const icon = wrapper.find('.fas.fa-building')
        expect(icon.exists()).toBe(true)
    })

    it('should display correct icon for no correct type', () => {
        const mockActivity = TestUtils.createMockActivity({
            types: []
        })

        const wrapper = mount(ActivityCard, {
            props: {
                activity: mockActivity,
                total: 3,
                index: 1
            }
        })

        const icon = wrapper.find('.fas.fa-map-marker-alt')
        expect(icon.exists()).toBe(true)
    })

    it('should emit remove event when delete button is clicked', async () => {
        const mockActivity = TestUtils.createMockActivity()
        const wrapper = mount(ActivityCard, {
            props: {
                activity: mockActivity,
                total: 3,
                index: 1
            }
        })

        const removeButton = wrapper.find('.btn-outline-danger')
        await removeButton.trigger('click')

        expect(wrapper.emitted('remove')).toBeTruthy()
        expect(wrapper.emitted('remove')).toHaveLength(1)
    })

    /*it('should emit changeOrder event when order button is clicked', async () => {
        const mockActivity = TestUtils.createMockActivity()
        const wrapper = mount(ActivityCard, {
            props: {
                activity: mockActivity,
                total: 3,
                index: 1
            }
        })

        const orderButton = wrapper.find('.btn-outline-secondary')
        await orderButton.trigger('click')

        expect(wrapper.emitted('changeOrder')).toBeTruthy()
        expect(wrapper.emitted('changeOrder')).toHaveLength(1)
    })*/

    /*it('should not show order button for last item', () => {
        const mockActivity = TestUtils.createMockActivity()
        const wrapper = mount(ActivityCard, {
            props: {
                activity: mockActivity,
                total: 3,
                index: 2
            }
        })

        const orderButton = wrapper.find('.btn-outline-secondary')
        expect(orderButton.exists()).toBe(false)
    })*/

    it('should display travel time when provided', () => {
        const mockActivity = TestUtils.createMockActivity({
            travelTime: '15min'
        })

        const wrapper = mount(ActivityCard, {
            props: {
                activity: mockActivity,
                total: 3,
                index: 1
            }
        })

        expect(wrapper.text()).toContain('15min')
    })

    it('should not display travel time when undefined', () => {
        const mockActivity = TestUtils.createMockActivity({
            travelTime: undefined
        })

        const wrapper = mount(ActivityCard, {
            props: {
                activity: mockActivity,
                total: 3,
                index: 1
            }
        })

        const travelTimeSpan = wrapper.find('.text-success')
        expect(travelTimeSpan.text()).toBe('')
    })
})
